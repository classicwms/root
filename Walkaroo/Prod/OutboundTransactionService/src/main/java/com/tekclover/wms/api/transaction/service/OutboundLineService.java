package com.tekclover.wms.api.transaction.service;

import java.lang.reflect.InvocationTargetException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.persistence.EntityNotFoundException;
import javax.sql.DataSource;

import com.microsoft.sqlserver.jdbc.SQLServerException;
import com.tekclover.wms.api.transaction.config.dynamicConfig.DataBaseContextHolder;
import com.tekclover.wms.api.transaction.model.deliveryconfirmation.DeliveryConfirmation;
import com.tekclover.wms.api.transaction.model.inbound.inventory.v2.IInventoryImpl;
import com.tekclover.wms.api.transaction.repository.*;
import org.hibernate.exception.LockAcquisitionException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.expression.ParseException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.Transactional;

import com.tekclover.wms.api.transaction.controller.exception.BadRequestException;
import com.tekclover.wms.api.transaction.model.IKeyValuePair;
import com.tekclover.wms.api.transaction.model.auth.AuthToken;
import com.tekclover.wms.api.transaction.model.dto.DeliveryConfirmationImplV3;
import com.tekclover.wms.api.transaction.model.dto.FetchImpl;
import com.tekclover.wms.api.transaction.model.dto.ImBasicData1;
import com.tekclover.wms.api.transaction.model.dto.StatusId;
import com.tekclover.wms.api.transaction.model.dto.StorageBin;
import com.tekclover.wms.api.transaction.model.dto.StorageBinV2;
import com.tekclover.wms.api.transaction.model.dto.Warehouse;
import com.tekclover.wms.api.transaction.model.impl.OrderStatusReportImpl;
import com.tekclover.wms.api.transaction.model.impl.OutBoundLineImpl;
import com.tekclover.wms.api.transaction.model.impl.ShipmentDispatchSummaryReportImpl;
import com.tekclover.wms.api.transaction.model.impl.StockMovementReportImpl;
import com.tekclover.wms.api.transaction.model.inbound.inventory.Inventory;
import com.tekclover.wms.api.transaction.model.inbound.inventory.InventoryMovement;
import com.tekclover.wms.api.transaction.model.inbound.inventory.v2.InventoryV2;
import com.tekclover.wms.api.transaction.model.inbound.putaway.v2.InboundReversalInput;
import com.tekclover.wms.api.transaction.model.outbound.AddOutboundLine;
import com.tekclover.wms.api.transaction.model.outbound.OutboundHeader;
import com.tekclover.wms.api.transaction.model.outbound.OutboundLine;
import com.tekclover.wms.api.transaction.model.outbound.OutboundLineInterim;
import com.tekclover.wms.api.transaction.model.outbound.SearchOutboundLine;
import com.tekclover.wms.api.transaction.model.outbound.SearchOutboundLineReport;
import com.tekclover.wms.api.transaction.model.outbound.SearchOutboundLineReportV2;
import com.tekclover.wms.api.transaction.model.outbound.UpdateOutboundLine;
import com.tekclover.wms.api.transaction.model.outbound.ordermangement.OrderManagementLine;
import com.tekclover.wms.api.transaction.model.outbound.ordermangement.UpdateOrderManagementLine;
import com.tekclover.wms.api.transaction.model.outbound.ordermangement.v2.OrderManagementLineV2;
import com.tekclover.wms.api.transaction.model.outbound.outboundreversal.AddOutboundReversal;
import com.tekclover.wms.api.transaction.model.outbound.outboundreversal.OutboundReversal;
import com.tekclover.wms.api.transaction.model.outbound.outboundreversal.v2.OutboundReversalV2;
import com.tekclover.wms.api.transaction.model.outbound.pickup.PickupHeader;
import com.tekclover.wms.api.transaction.model.outbound.pickup.PickupLine;
import com.tekclover.wms.api.transaction.model.outbound.pickup.UpdatePickupHeader;
import com.tekclover.wms.api.transaction.model.outbound.pickup.v2.PickupHeaderV2;
import com.tekclover.wms.api.transaction.model.outbound.pickup.v2.PickupLineV2;
import com.tekclover.wms.api.transaction.model.outbound.preoutbound.v2.OutboundIntegrationHeaderV2;
import com.tekclover.wms.api.transaction.model.outbound.quality.QualityHeader;
import com.tekclover.wms.api.transaction.model.outbound.quality.QualityLine;
import com.tekclover.wms.api.transaction.model.outbound.quality.v2.QualityHeaderV2;
import com.tekclover.wms.api.transaction.model.outbound.quality.v2.QualityLineV2;
import com.tekclover.wms.api.transaction.model.outbound.v2.DCReversalRequest;
import com.tekclover.wms.api.transaction.model.outbound.v2.OutboundHeaderV2;
import com.tekclover.wms.api.transaction.model.outbound.v2.OutboundLineOutput;
import com.tekclover.wms.api.transaction.model.outbound.v2.OutboundLineV2;
import com.tekclover.wms.api.transaction.model.outbound.v2.SearchOutboundLineV2;
import com.tekclover.wms.api.transaction.model.report.FindImBasicData1;
import com.tekclover.wms.api.transaction.model.report.SearchOrderStatusReport;
import com.tekclover.wms.api.transaction.model.report.StockMovementReport;
import com.tekclover.wms.api.transaction.model.report.StockMovementReport1;
import com.tekclover.wms.api.transaction.model.trans.InventoryTrans;
import com.tekclover.wms.api.transaction.model.warehouse.inbound.confirmation.AXApiResponse;
import com.tekclover.wms.api.transaction.model.warehouse.outbound.v3.DeliveryConfirmationLineV3;
import com.tekclover.wms.api.transaction.model.warehouse.outbound.v3.DeliveryConfirmationV3;
import com.tekclover.wms.api.transaction.model.warehouse.outbound.v3.ReversalLineV3;
import com.tekclover.wms.api.transaction.model.warehouse.outbound.v3.ReversalV3;
import com.tekclover.wms.api.transaction.repository.specification.ImBasicData1Specification;
import com.tekclover.wms.api.transaction.repository.specification.OutboundLineReportSpecification;
import com.tekclover.wms.api.transaction.repository.specification.OutboundLineReportV2Specification;
import com.tekclover.wms.api.transaction.repository.specification.OutboundLineSpecification;
import com.tekclover.wms.api.transaction.repository.specification.OutboundLineV2Specification;
import com.tekclover.wms.api.transaction.util.CommonUtils;
import com.tekclover.wms.api.transaction.util.DateUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class OutboundLineService extends BaseService {
    @Autowired
    private OutboundLineInterimRepository outboundLineInterimRepository;

    @Autowired
    private InboundLineV2Repository inboundLineV2Repository;

    @Autowired
    private OutboundHeaderRepository outboundHeaderRepository;

    @Autowired
    private OutboundLineRepository outboundLineRepository;

    @Autowired
    private InboundLineRepository inboundLineRepository;

    @Autowired
    private OutboundHeaderService outboundHeaderService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private QualityHeaderService qualityHeaderService;

    @Autowired
    private QualityLineService qualityLineService;

    @Autowired
    private QualityLineRepository qualityLineRepository;

    @Autowired
    private PickupLineService pickupLineService;

    @Autowired
    private PickupHeaderService pickupHeaderService;

    @Autowired
    private PickupLineRepository pickupLineRepository;

    @Autowired
    private OrderManagementLineService orderManagementLineService;

    @Autowired
    private OutboundReversalService outboundReversalService;

    @Autowired
    private PreOutboundHeaderRepository preOutboundHeaderRepository;

    @Autowired
    private PreOutboundLineRepository preOutboundLineRepository;

    @Autowired
    private MastersService mastersService;

    @Autowired
    private AuthTokenService authTokenService;

    @Autowired
    private WarehouseService warehouseService;

    @Autowired
    private OrderManagementLineRepository orderManagementLineRepository;

    @Autowired
    private ImBasicData1Repository imbasicdata1Repository;

    @Autowired
    private StockMovementReport1Repository stockMovementReport1Repository;

    @Autowired
    DeliveryConfirmationService deliveryConfirmationService;

    //------------------------------------------------------------------------------------------------------
    @Autowired
    private PreOutboundHeaderV2Repository preOutboundHeaderV2Repository;

    @Autowired
    private PreOutboundLineV2Repository preOutboundLineV2Repository;

    @Autowired
    private OutboundHeaderV2Repository outboundHeaderV2Repository;

    @Autowired
    private OutboundLineV2Repository outboundLineV2Repository;

    @Autowired
    private OrderManagementHeaderV2Repository orderManagementHeaderV2Repository;

    @Autowired
    private OrderManagementLineV2Repository orderManagementLineV2Repository;

    @Autowired
    private PickupHeaderV2Repository pickupHeaderV2Repository;

    @Autowired
    private PickupLineV2Repository pickupLineV2Repository;

    @Autowired
    private QualityHeaderV2Repository qualityHeaderV2Repository;

    @Autowired
    private QualityLineV2Repository qualityLineV2Repository;

    @Autowired
    private InventoryV2Repository inventoryV2Repository;

    @Autowired
    private InventoryTransRepository inventoryTransRepository;

    @Autowired
    private StagingLineV2Repository stagingLineV2Repository;

    String statusDescription = null;

    @Autowired
    DeliveryConfirmationRepository deliveryConfirmationRepository;
    //------------------------------------------------------------------------------------------------------

    /**
     * getOutboundLines
     *
     * @return
     */
    public List<OutboundLine> getOutboundLines() {
        List<OutboundLine> outboundLineList = outboundLineRepository.findAll();
        outboundLineList = outboundLineList.stream().filter(n -> n.getDeletionIndicator() == 0).collect(Collectors.toList());
        return outboundLineList;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @return
     */
    public List<OutboundLine> getOutboundLine(String warehouseId, String preOutboundNo,
                                              String refDocNumber, String partnerCode) {
        List<OutboundLine> outboundLine =
                outboundLineRepository.findByWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndDeletionIndicator(
                        warehouseId, preOutboundNo, refDocNumber, partnerCode, 0L);
        if (outboundLine != null) {
            return outboundLine;
        } else {
            throw new BadRequestException("The given OutboundLine ID : "
                    + "warehouseId : " + warehouseId
                    + ", preOutboundNo : " + preOutboundNo
                    + ", refDocNumber : " + refDocNumber
                    + ", partnerCode : " + partnerCode
                    + " doesn't exist.");
        }
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param statusIds
     * @return
     */
    public long getOutboundLine(String warehouseId, String preOutboundNo,
                                String refDocNumber, String partnerCode, List<Long> statusIds) {
        long outboundLineCount =
                outboundLineRepository.getOutboudLineByWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndStatusIdInAndDeletionIndicator(
                        warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIds, 0);
        return outboundLineCount;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param statusIds
     * @return
     */
    public List<OutboundLine> findOutboundLineByStatus(String warehouseId, String preOutboundNo,
                                                       String refDocNumber, String partnerCode, List<Long> statusIds) {
        List<OutboundLine> outboundLine;
        try {
            outboundLine = outboundLineRepository.findByWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndStatusIdInAndDeletionIndicator(
                    warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIds, 0L);
            if (outboundLine == null) {
                throw new BadRequestException("The given OutboundLine ID : "
                        + "warehouseId : " + warehouseId
                        + ", preOutboundNo : " + preOutboundNo
                        + ", refDocNumber : " + refDocNumber
                        + ", partnerCode : " + partnerCode
                        + " doesn't exist.");
            }
            return outboundLine;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;

    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<OutboundLine> getOutboundLine(String warehouseId, String preOutboundNo,
                                              String refDocNumber) {
        List<OutboundLine> outboundLine =
                outboundLineRepository.findByWarehouseIdAndPreOutboundNoAndRefDocNumberAndReferenceField2AndDeletionIndicator(
                        warehouseId, preOutboundNo, refDocNumber, null, 0L);
        if (!outboundLine.isEmpty()) {
            return outboundLine;
        } else {
            return null;
        }
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<OutboundLine> getOutboundLineForReports(String warehouseId, String preOutboundNo,
                                                        String refDocNumber) {
        List<OutboundLine> outboundLine =
                outboundLineRepository.findByWarehouseIdAndPreOutboundNoAndRefDocNumberAndReferenceField2AndDeletionIndicator(
                        warehouseId, preOutboundNo, refDocNumber, null, 0L);
        if (outboundLine != null) {
            return outboundLine;
        } else {
            throw new BadRequestException("The given OutboundLine ID : "
                    + "warehouseId : " + warehouseId
                    + ", preOutboundNo : " + preOutboundNo
                    + ", refDocNumber : " + refDocNumber
                    + " doesn't exist.");
        }
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getCountofOrderedLines(String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> countofOrderedLines = outboundLineRepository.getCountofOrderedLines(warehouseId, preOutboundNo, refDocNumber);
        return countofOrderedLines;
    }

    /**
     * getSumOfOrderedQty
     *
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getSumOfOrderedQty(String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> sumOfOrderedQty = outboundLineRepository.getSumOfOrderedQty(warehouseId, preOutboundNo, refDocNumber);
        return sumOfOrderedQty;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @return
     */
    public Long getSumOfOrderedQtyByPartnerCode(String warehouseId, List<String> preOutboundNo, List<String> refDocNumber, String partnerCode) {
        Long sumOfOrderedQty = outboundLineRepository.getSumOfOrderedQtyByPartnerCode(warehouseId, preOutboundNo, refDocNumber, partnerCode);
        return sumOfOrderedQty;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getDeliveryLines(String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> deliveryLines = outboundLineRepository.getDeliveryLines(warehouseId, preOutboundNo, refDocNumber);
        return deliveryLines;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getDeliveryQty(String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> deliveryQtyList = outboundLineRepository.getDeliveryQty(warehouseId, preOutboundNo, refDocNumber);
        return deliveryQtyList;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @return
     */
    public Long getDeliveryQtyByPartnerCode(String warehouseId, List<String> preOutboundNo, List<String> refDocNumber, String partnerCode) {
        Long deliveryQty = outboundLineRepository.getDeliveryQtyByPartnerCode(warehouseId, preOutboundNo, refDocNumber, partnerCode);
        return deliveryQty;
    }

    /**
     * @param preOBNo
     * @param obLineNo
     * @param itemCode
     * @return
     */
    public List<Long> getLineShipped(String preOBNo, Long obLineNo, String itemCode) {
        List<Long> lineShippedList = outboundLineRepository.findLineShipped(preOBNo, obLineNo, itemCode);
        return lineShippedList;
    }

    /**
     * @param refDocNumber
     * @return
     */
    public List<OutBoundLineImpl> getOutBoundLineDataForOutBoundHeader(List<String> refDocNumber) {
        List<OutBoundLineImpl> outBoundLines = outboundLineRepository.getOutBoundLineDataForOutBoundHeader(refDocNumber);
        return outBoundLines;
    }

    /**
     * Pass the Selected WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE in OUTBOUNDLINE table and
     * update SATATU_ID as 48
     *
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param lineNumber
     * @param itemCode
     * @return
     * @return
     */
    public OutboundLine getOutboundLine(String warehouseId, String preOutboundNo, String refDocNumber, String partnerCode,
                                        Long lineNumber, String itemCode) {
        OutboundLine outboundLine = outboundLineRepository.findByWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndLineNumberAndItemCodeAndDeletionIndicator(
                warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode, 0L);
        if (outboundLine != null) {
            return outboundLine;
        }
        throw new BadRequestException("The given OutboundLine ID : " +
                "warehouseId:" + warehouseId +
                ",preOutboundNo:" + preOutboundNo +
                ",refDocNumber:" + refDocNumber +
                ",partnerCode:" + partnerCode +
                ",lineNumber:" + lineNumber +
                ",itemCode:" + itemCode +
                " doesn't exist.");
    }

    /**
     * @param refDocNo
     * @return
     */
    public List<Long> getLineItem_NByRefDocNoAndRefField2IsNull(List<String> refDocNo, Date startDate, Date endDate) {
        List<Long> lineItems =
                outboundLineRepository.findLineItem_NByRefDocNoAndRefField2IsNull(refDocNo, startDate, endDate);
        return lineItems;
    }

    /**
     * @param refDocNo
     * @return
     */
    public List<Long> getLineItem_NByRefDocNoAndRefField2IsNull(List<String> refDocNo) {
        List<Long> lineItems =
                outboundLineRepository.findLineItem_NByRefDocNoAndRefField2IsNull(refDocNo);
        return lineItems;
    }

    /**
     * @param refDocNo
     * @return
     */
    public List<Long> getShippedLines(List<String> refDocNo, Date startDate, Date endDate) {
        List<Long> lineItems = outboundLineRepository.findShippedLines(refDocNo, startDate, endDate);
        return lineItems;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<OutboundLine> findOutboundLine(SearchOutboundLine searchOutboundLine)
            throws ParseException, java.text.ParseException {

        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }

            OutboundLineSpecification spec = new OutboundLineSpecification(searchOutboundLine);
            List<OutboundLine> outboundLineSearchResults = outboundLineRepository.findAll(spec);

            /*
             * Pass WH-ID/REF_DOC_NO/PRE_OB_NO/OB_LINE_NO/ITM_CODE
             * PickConfirmQty & QCQty - from QualityLine table
             */
            if (outboundLineSearchResults != null) {
                for (OutboundLine outboundLineSearchResult : outboundLineSearchResults) {
                    Double qcQty = qualityLineRepository.getQualityLineCount(outboundLineSearchResult.getWarehouseId(),
                            outboundLineSearchResult.getRefDocNumber(), outboundLineSearchResult.getPreOutboundNo(),
                            outboundLineSearchResult.getLineNumber(), outboundLineSearchResult.getItemCode());
//					log.info("qcQty : " + qcQty);
                    if (qcQty != null) {
                        outboundLineSearchResult.setReferenceField10(String.valueOf(qcQty));
                    }

                    Double pickConfirmQty = pickupLineRepository.getPickupLineCount(outboundLineSearchResult.getWarehouseId(),
                            outboundLineSearchResult.getRefDocNumber(), outboundLineSearchResult.getPreOutboundNo(),
                            outboundLineSearchResult.getLineNumber(), outboundLineSearchResult.getItemCode());
//					log.info("pickConfirmQty : " + pickConfirmQty);
                    if (pickConfirmQty != null) {
                        outboundLineSearchResult.setReferenceField9(String.valueOf(pickConfirmQty));
                    }
                }
            }
            return outboundLineSearchResults;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<OutboundLine> findOutboundLineNew(SearchOutboundLine searchOutboundLine)
            throws ParseException, java.text.ParseException {

        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }

            if (searchOutboundLine.getWarehouseId() == null || searchOutboundLine.getWarehouseId().isEmpty()) {
                searchOutboundLine.setWarehouseId(null);
            }
            if (searchOutboundLine.getPreOutboundNo() == null || searchOutboundLine.getPreOutboundNo().isEmpty()) {
                searchOutboundLine.setPreOutboundNo(null);
            }
            if (searchOutboundLine.getRefDocNumber() == null || searchOutboundLine.getRefDocNumber().isEmpty()) {
                searchOutboundLine.setRefDocNumber(null);
            }
            if (searchOutboundLine.getLineNumber() == null || searchOutboundLine.getLineNumber().isEmpty()) {
                searchOutboundLine.setLineNumber(null);
            }
            if (searchOutboundLine.getItemCode() == null || searchOutboundLine.getItemCode().isEmpty()) {
                searchOutboundLine.setItemCode(null);
            }
            if (searchOutboundLine.getStatusId() == null || searchOutboundLine.getStatusId().isEmpty()) {
                searchOutboundLine.setStatusId(null);
            }
            if (searchOutboundLine.getOrderType() == null || searchOutboundLine.getOrderType().isEmpty()) {
                searchOutboundLine.setOrderType(null);
            }
            if (searchOutboundLine.getPartnerCode() == null || searchOutboundLine.getPartnerCode().isEmpty()) {
                searchOutboundLine.setPartnerCode(null);
            }

            List<OutboundLine> outboundLineSearchResults = outboundLineRepository.findOutboundLineNew(searchOutboundLine.getWarehouseId(),
                    searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate(), searchOutboundLine.getPreOutboundNo(),
                    searchOutboundLine.getRefDocNumber(), searchOutboundLine.getLineNumber(), searchOutboundLine.getItemCode(),
                    searchOutboundLine.getStatusId(), searchOutboundLine.getOrderType(), searchOutboundLine.getPartnerCode());


            return outboundLineSearchResults;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @throws Exception
     */
//	@Scheduled(cron = "0 0/32 11 * * *")
    public void scheduleStockMovementReport() throws Exception {
        log.info("scheduleStockMovementReport---STARTED-------> : " + new Date());
        FindImBasicData1 searchImBasicData1 = new FindImBasicData1();
        Date dateFrom = DateUtils.convertStringToDateByYYYYMMDD("2022-06-20");
        Date dateTo = new Date();
        Date[] dates = DateUtils.addTimeToDatesForSearch(dateFrom, dateTo);
        searchImBasicData1.setWarehouseId(WAREHOUSE_ID_110);
        searchImBasicData1.setFromCreatedOn(dates[0]);
        searchImBasicData1.setToCreatedOn(dates[1]);

        ImBasicData1Specification spec = new ImBasicData1Specification(searchImBasicData1);
        List<ImBasicData1> resultsImBasicData1 = imbasicdata1Repository.findAll(spec);
        log.info("resultsImBasicData1 : " + resultsImBasicData1.size());

        List<String> itemCodeList = resultsImBasicData1.stream().map(ImBasicData1::getItemCode).collect(Collectors.toList());
        log.info("itemCodeList : " + itemCodeList.size());

        itemCodeList.stream().forEach(i -> {
            try {
                findLinesForStockMovementForScheduler(WAREHOUSE_ID_110, i, dates[0], dates[1]);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        log.info("scheduleStockMovementReport---COMPLETED-------> : " + new Date());
    }

    /**
     * @param warehouseId
     * @param itemCode
     * @param fromDate
     * @param toDate
     * @throws ParseException
     */
    public void findLinesForStockMovementForScheduler(String warehouseId, String itemCode, Date fromDate, Date toDate)
            throws ParseException {
        try {
            List<StockMovementReportImpl> allLineData = new ArrayList<>();
            List<StockMovementReportImpl> outboundLineSearchResults =
                    outboundLineRepository.findOutboundLineForStockMovement(Arrays.asList(itemCode), Arrays.asList(warehouseId), 59L, fromDate, toDate);

            List<StockMovementReportImpl> inboundLineSearchResults =
                    inboundLineRepository.findInboundLineForStockMovement(Arrays.asList(itemCode), Arrays.asList(warehouseId), Arrays.asList(14L, 20L, 24L));

            allLineData.addAll(outboundLineSearchResults);
            allLineData.addAll(inboundLineSearchResults);

            List<StockMovementReport1> stockMovementReports = new ArrayList<>();
            allLineData.forEach(data -> {
                StockMovementReport1 stockMovementReport = new StockMovementReport1();
                BeanUtils.copyProperties(data, stockMovementReport, CommonUtils.getNullPropertyNames(data));
                if (data.getConfirmedOn() == null) {
                    Date date = inboundLineRepository.findDateFromPutawayLine(stockMovementReport.getDocumentNumber(), stockMovementReport.getItemCode());
                    stockMovementReport.setConfirmedOn(date);
                }
                stockMovementReports.add(stockMovementReport);
            });
            stockMovementReport1Repository.saveAll(stockMovementReports);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<StockMovementReport> findLinesForStockMovement(SearchOutboundLine searchOutboundLine)
            throws ParseException, java.text.ParseException {
        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }

            log.info("searchOutboundLine.getWarehouseId() :  " + searchOutboundLine.getWarehouseId());
            List<StockMovementReportImpl> allLineData = new ArrayList<>();
            List<StockMovementReportImpl> outboundLineSearchResults =
                    outboundLineRepository.findOutboundLineForStockMovement(searchOutboundLine.getItemCode(), searchOutboundLine.getWarehouseId(),
                            59L, searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            List<StockMovementReportImpl> inboundLineSearchResults =
                    inboundLineRepository.findInboundLineForStockMovement(searchOutboundLine.getItemCode(), searchOutboundLine.getWarehouseId(),
                            Arrays.asList(14L, 20L, 24L));

            allLineData.addAll(outboundLineSearchResults);
            allLineData.addAll(inboundLineSearchResults);

            List<StockMovementReport> stockMovementReports = new ArrayList<>();
            allLineData.forEach(data -> {
                StockMovementReport stockMovementReport = new StockMovementReport();
                BeanUtils.copyProperties(data, stockMovementReport, CommonUtils.getNullPropertyNames(data));
                if (data.getConfirmedOn() == null) {
                    Date date = inboundLineRepository.findDateFromPutawayLine(stockMovementReport.getDocumentNumber(), stockMovementReport.getItemCode());
                    stockMovementReport.setConfirmedOn(date);
                }
                stockMovementReports.add(stockMovementReport);
            });
            log.info("stockMovementReports :  " + stockMovementReports);
            stockMovementReports.sort(Comparator.comparing(StockMovementReport::getConfirmedOn));
            return stockMovementReports;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<ShipmentDispatchSummaryReportImpl> findOutboundLineShipmentReport(SearchOutboundLine searchOutboundLine)
            throws ParseException, java.text.ParseException {
        List<ShipmentDispatchSummaryReportImpl> outboundLineSearchResults =
                outboundLineRepository.getOrderLinesForShipmentDispatchReport(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate(), searchOutboundLine.getWarehouseId().get(0));

        return outboundLineSearchResults;
    }

    /**
     * @param searchOutboundLineReport
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<OutboundLine> findOutboundLineReport(SearchOutboundLineReport searchOutboundLineReport)
            throws ParseException, java.text.ParseException {
        if (searchOutboundLineReport.getStartConfirmedOn() != null && searchOutboundLineReport.getEndConfirmedOn() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLineReport.getStartConfirmedOn(), searchOutboundLineReport.getEndConfirmedOn());
            searchOutboundLineReport.setStartConfirmedOn(dates[0]);
            searchOutboundLineReport.setEndConfirmedOn(dates[1]);
        }

        OutboundLineReportSpecification spec = new OutboundLineReportSpecification(searchOutboundLineReport);
        List<OutboundLine> results = outboundLineRepository.findAll(spec);
        log.info("results: " + results);
        return results;
    }

    /**
     * findOutboundLineOrderStatusReport
     *
     * @param searchOrderStatusReport
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<OrderStatusReportImpl> findOutboundLineOrderStatusReport(SearchOrderStatusReport searchOrderStatusReport)
            throws ParseException, java.text.ParseException {
        if (searchOrderStatusReport.getFromDeliveryDate() != null && searchOrderStatusReport.getToDeliveryDate() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchOrderStatusReport.getFromDeliveryDate(),
                    searchOrderStatusReport.getToDeliveryDate());
            searchOrderStatusReport.setFromDeliveryDate(dates[0]);
            searchOrderStatusReport.setToDeliveryDate(dates[1]);
        }

        log.info("findOutboundLineOrderStatusReport: " + searchOrderStatusReport);
        List<OrderStatusReportImpl> results = outboundLineRepository.getOrderStatusReportFromOutboundLines(
                searchOrderStatusReport.getLanguageId(),
                searchOrderStatusReport.getCompanyCodeId(),
                searchOrderStatusReport.getPlantId(),
                searchOrderStatusReport.getWarehouseId(),
                searchOrderStatusReport.getItemCode(),
                searchOrderStatusReport.getFromDeliveryDate(),
                searchOrderStatusReport.getToDeliveryDate());
        log.info("OrderStatusReportImpl: " + results.size());
        return results;
    }


    /**
     * createOutboundLine
     *
     * @param newOutboundLine
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public OutboundLine createOutboundLine(AddOutboundLine newOutboundLine, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        OutboundLine dbOutboundLine = new OutboundLine();
        log.info("newOutboundLine : " + newOutboundLine);
        BeanUtils.copyProperties(newOutboundLine, dbOutboundLine);
        dbOutboundLine.setDeletionIndicator(0L);
        dbOutboundLine.setCreatedBy(loginUserID);
        dbOutboundLine.setUpdatedBy(loginUserID);
        dbOutboundLine.setCreatedOn(new Date());
        dbOutboundLine.setUpdatedOn(new Date());
        return outboundLineRepository.save(dbOutboundLine);
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public List<OutboundLine> deliveryConfirmation(String warehouseId, String preOutboundNo, String refDocNumber,
                                                   String partnerCode, String loginUserID) throws IllegalAccessException, InvocationTargetException {
        /*--------------------OutboundLine-Check---------------------------------------------------------------------------*/
        List<Long> statusIds = Arrays.asList(59L);
        long outboundLineProcessedCount = getOutboundLine(warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIds);
        log.info("outboundLineProcessedCount : " + outboundLineProcessedCount);
        boolean isAlreadyProcessed = (outboundLineProcessedCount > 0 ? true : false);
        log.info("outboundLineProcessed Already Processed? : " + isAlreadyProcessed);
        if (isAlreadyProcessed) {
            throw new BadRequestException("Order is already processed.");
        }

        /*--------------------OrderManagementLine-Check---------------------------------------------------------------------*/
        // OrderManagementLine checking for STATUS_ID - 42L, 43L
        long orderManagementLineCount = orderManagementLineService.getOrderManagementLine(warehouseId, refDocNumber, preOutboundNo, Arrays.asList(42L, 43L));
        boolean isConditionMet = (orderManagementLineCount > 0 ? true : false);
        log.info("orderManagementLineCount ---- isConditionMet : " + isConditionMet);
        if (isConditionMet) {
            throw new BadRequestException("OrderManagementLine is not completely Processed.");
        }

        /*--------------------PickupHeader-Check---------------------------------------------------------------------*/
        // PickupHeader checking for STATUS_ID - 48
        long pickupHeaderCount = pickupHeaderService.getPickupHeaderCountForDeliveryConfirmation(warehouseId, refDocNumber, preOutboundNo, 48L);
        isConditionMet = (pickupHeaderCount > 0 ? true : false);
        log.info("pickupHeaderCount ---- isConditionMet : " + isConditionMet);
        if (isConditionMet) {
            throw new BadRequestException("Pickup is not completely Processed.");
        }

        // QualityHeader checking for STATUS_ID - 54
        long qualityHeaderCount = qualityHeaderService.getQualityHeaderCountForDeliveryConfirmation(warehouseId, refDocNumber, preOutboundNo, 54L);
        isConditionMet = (qualityHeaderCount > 0 ? true : false);
        log.info("qualityHeaderCount ---- isConditionMet : " + isConditionMet);
        if (isConditionMet) {
            throw new BadRequestException("Quality check is not completely Processed.");
        }

        //----------------------------------------------------------------------------------------------------------
        List<Long> statusIdsToBeChecked = Arrays.asList(57L, 47L, 51L, 41L);
        long outboundLineListCount = getOutboundLine(warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIdsToBeChecked);
        log.info("outboundLineListCount : " + outboundLineListCount);
        isConditionMet = (outboundLineListCount > 0 ? true : false);
        log.info("isConditionMet : " + isConditionMet);

        AXApiResponse axapiResponse = null;
        if (!isConditionMet) {
            throw new BadRequestException("OutboundLine: Order is not completely Processed.");
        } else {
            log.info("Order can be Processed.");
            /*
             * Call this respective API end points when REF_DOC_NO is confirmed with STATUS_ID = 59 in OUTBOUNDHEADER and
             * OUTBOUNDLINE tables and based on OB_ORD_TYP_ID as per API document
             */
            OutboundHeader confirmedOutboundHeader = outboundHeaderService.getOutboundHeader(warehouseId, preOutboundNo, refDocNumber);
            List<OutboundLine> confirmedOutboundLines = getOutboundLine(warehouseId, preOutboundNo, refDocNumber);
            log.info("OutboundOrderTypeId : " + confirmedOutboundHeader.getOutboundOrderTypeId());
            log.info("confirmedOutboundLines: " + confirmedOutboundLines);

            /*---------------------AXAPI-integration----------------------------------------------------------*/

            // if OB_ORD_TYP_ID = 0 in OUTBOUNDHEADER table - call Shipment Confirmation
//            if (confirmedOutboundHeader.getOutboundOrderTypeId() == 0L && confirmedOutboundLines != null) {
//                axapiResponse = postShipment(confirmedOutboundHeader, confirmedOutboundLines);
//                log.info("AXApiResponse: " + axapiResponse);
//            }
//
//            // if OB_ORD_TYP_ID = 1 in OUTBOUNDHEADER table - Interwarehouse Shipment Confirmation
//            if (confirmedOutboundHeader.getOutboundOrderTypeId() == 1L && confirmedOutboundLines != null) {
//                axapiResponse = postInterwarehouseShipment(confirmedOutboundHeader, confirmedOutboundLines);
//                log.info("AXApiResponse: " + axapiResponse);
//            }
//
//            //  if OB_ORD_TYP_ID = 2 in OUTBOUNDHEADER table - Return PO Confirmation
//            if (confirmedOutboundHeader.getOutboundOrderTypeId() == 2L && confirmedOutboundLines != null) {
//                axapiResponse = postReturnPO(confirmedOutboundHeader, confirmedOutboundLines);
//                log.info("AXApiResponse: " + axapiResponse);
//            }
//
//            // if OB_ORD_TYP_ID = 3 in OUTBOUNDHEADER table - Sale Order Confirmation - True Express
//            if (confirmedOutboundHeader.getOutboundOrderTypeId() == 3L && confirmedOutboundLines != null) {
//                axapiResponse = postSalesOrder(confirmedOutboundHeader, confirmedOutboundLines);
//                log.info("AXApiResponse: " + axapiResponse);
//            }
        }

        if (axapiResponse.getStatusCode() != null && axapiResponse.getStatusCode().equalsIgnoreCase("200")) {
            try {
                Long STATUS_ID_59 = 59L;
                List<Long> statusId57 = Arrays.asList(57L);
                AuthToken authTokenForIDService = authTokenService.getIDMasterServiceAuthToken();
                List<OutboundLine> outboundLineByStatus57List = findOutboundLineByStatus(warehouseId, preOutboundNo, refDocNumber, partnerCode, statusId57);

                // ----------------OoutboundLine update-----------------------------------------------------------------------------------------
                List<Long> lineNumbers = outboundLineByStatus57List.stream().map(OutboundLine::getLineNumber).collect(Collectors.toList());
                List<String> itemCodes = outboundLineByStatus57List.stream().map(OutboundLine::getItemCode).collect(Collectors.toList());

                outboundLineRepository.updateOutboundLineStatus(warehouseId, refDocNumber, STATUS_ID_59, lineNumbers);
                log.info("OutboundLine updated ");

                //----------------Outbound Header update----------------------------------------------------------------------------------------
                outboundHeaderRepository.updateOutboundHeaderStatus(warehouseId, refDocNumber, STATUS_ID_59, new Date());
                OutboundHeader isOrderConfirmedOutboundHeader = outboundHeaderService.getOutboundHeader(warehouseId, preOutboundNo, refDocNumber);
                log.info("OutboundHeader updated----1---> : " + isOrderConfirmedOutboundHeader.getRefDocNumber() + "---" + isOrderConfirmedOutboundHeader.getStatusId());
                if (isOrderConfirmedOutboundHeader.getStatusId() != 59L) {
                    log.info("OutboundHeader is still updated not updated.");
                    log.info("Updating again OutboundHeader.");
                    isOrderConfirmedOutboundHeader.setStatusId(STATUS_ID_59);
                    isOrderConfirmedOutboundHeader.setUpdatedBy(loginUserID);
                    isOrderConfirmedOutboundHeader.setUpdatedOn(new Date());
                    isOrderConfirmedOutboundHeader.setDeliveryConfirmedOn(new Date());
                    outboundHeaderRepository.saveAndFlush(isOrderConfirmedOutboundHeader);
                    log.info("OutboundHeader updated---2---> : " + isOrderConfirmedOutboundHeader.getRefDocNumber() + "---" + isOrderConfirmedOutboundHeader.getStatusId());
                }

                //----------------Preoutbound Line----------------------------------------------------------------------------------------------
                preOutboundLineRepository.updatePreOutboundLineStatus(warehouseId, refDocNumber, STATUS_ID_59);
                log.info("PreOutbound Line updated");

                //----------------Preoutbound Header--------------------------------------------------------------------------------------------
                StatusId idStatus = idmasterService.getStatus(STATUS_ID_59, warehouseId, authTokenForIDService.getAccess_token());
                preOutboundHeaderRepository.updatePreOutboundHeaderStatus(warehouseId, refDocNumber, STATUS_ID_59, idStatus.getStatus());
                log.info("PreOutbound Header updated");

                /*-----------------Inventory Updates---------------------------*/
                List<QualityLine> dbQualityLine = qualityLineService.getQualityLine(warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumbers, itemCodes);
                Long BIN_CL_ID = 5L;
                for (QualityLine qualityLine : dbQualityLine) {
                    //------------Update Lock applied---------------------------------------------------------------------------------
                    List<Inventory> inventoryList = inventoryService.getInventoryForDeliveryConfirmtion(qualityLine.getWarehouseId(),
                            qualityLine.getItemCode(), qualityLine.getPickPackBarCode(), BIN_CL_ID);
                    for (Inventory inventory : inventoryList) {
                        Double INV_QTY = inventory.getInventoryQuantity() - qualityLine.getQualityQty();

                        if (INV_QTY < 0) {
                            INV_QTY = 0D;
                        }

                        if (INV_QTY >= 0) {
                            inventory.setInventoryQuantity(INV_QTY);

                            // INV_QTY > 0 then, update Inventory Table
                            inventory = inventoryRepository.save(inventory);
                        }
                    }
                    log.info("Inventory updated");
                }

                /*-------------------Inserting record in InventoryMovement-------------------------------------*/
                Long BIN_CLASS_ID = 5L;
                AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
                StorageBin storageBin = mastersService.getStorageBin(warehouseId, BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
                String movementDocumentNo = refDocNumber;
                String stBin = storageBin.getStorageBin();
                String movementQtyValue = "N";

                List<PickupLine> dbPickupLine = pickupLineService.getPickupLine(warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumbers, itemCodes);
                log.info("dbPickupLine: " + dbPickupLine.size());
                if (dbPickupLine != null) {
                    List<InventoryMovement> newInventoryMovementList = new ArrayList<>();
                    for (PickupLine pickupLine : dbPickupLine) {
                        InventoryMovement inventoryMovement = createInventoryMovement(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, true);
                        newInventoryMovementList.add(inventoryMovement);
                    }
                    if (newInventoryMovementList.size() > 0) {
                        inventoryMovementRepository.saveAll(newInventoryMovementList);
                        log.info("InventoryMovement list created.");
                    }
                }
                return outboundLineByStatus57List;
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            String errorFromAXAPI = axapiResponse.getMessage();
            throw new BadRequestException("Error from AX: " + errorFromAXAPI);
        }
        return null;

        ////////////////////////////////////////////OLD_CODE////////////////////////////////////////////////////////////////////////
        /*
         * Pass the selected WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/ITEM_CODE/OB_LINE_NO values in OUTBOUNDLINE table and
         * Validate STATUS_ID = 55 or 47 or 51, if yes
         */
//		List<OutboundLine> responseOutboundLineList = new ArrayList<>();
//		for (OutboundLine outboundLine : outboundLineList) {
//			if (outboundLine.getStatusId() == 57L || outboundLine.getStatusId() == 47L || outboundLine.getStatusId() == 51L
//					|| outboundLine.getStatusId() == 41L) {
//				/*---------------------AXAPI-integration----------------------------------------------------------*/
//				// Checking the AX-API response
//				if (axapiResponse.getStatusCode() != null && axapiResponse.getStatusCode().equalsIgnoreCase("200")) {
//					if (outboundLine.getStatusId() == 57L) {
//						try {
//							// Pass the above values in OUTBOUNDHEADER and OUTBOUNDLINE tables and update STATUS_ID as "59"
//							try {
//								outboundLine.setStatusId(59L);
//								outboundLine.setUpdatedBy(loginUserID);
//								outboundLine.setUpdatedOn(new Date());
//								outboundLine = outboundLineRepository.save(outboundLine);
//								log.info("outboundLine updated : " + outboundLine);
//								responseOutboundLineList.add(outboundLine);
//							} catch (Exception e) {
//								e.printStackTrace();
//								log.error("deliveryConfirmation---OutboundLine update error: " + outboundLine);
//							}
//							
//							// OUTBOUNDHEADER update
//							try {
//								UpdateOutboundHeader updateOutboundHeader = new UpdateOutboundHeader();
//								updateOutboundHeader.setStatusId(59L);
//								updateOutboundHeader.setDeliveryConfirmedOn(new Date());
//								updateOutboundHeader.setUpdatedOn(new Date());
//								updateOutboundHeader.setUpdatedBy(loginUserID);
//								OutboundHeader updatedOutboundHeader = 
//										outboundHeaderService.updateOutboundHeader(warehouseId, preOutboundNo, refDocNumber, partnerCode, updateOutboundHeader, loginUserID);
//								log.info("updatedOutboundHeader updated : " + updatedOutboundHeader);
//							} catch (Exception e) {
//								e.printStackTrace();
//								log.error("deliveryConfirmation---UpdateOutboundHeader update error: [args]" + preOutboundNo + "," + refDocNumber + "," + partnerCode);
//							}
//							
//							//---------------------------------------------------------------------------------------------------------------------------
//							// QUALITYLINE - NOT REQUIRED TO UPDATE THE STATUS
//							try {
//								List<QualityLine> dbQualityLine = 
//										qualityLineService.getQualityLineForUpdateForDeliverConformation(warehouseId, preOutboundNo, refDocNumber, partnerCode, outboundLine.getLineNumber(), outboundLine.getItemCode());
//								
//								/*-----------------Inventory Updates---------------------------*/
//								// String warehouseId, String itemCode, Long binClassId
//								Long BIN_CL_ID = 5L;
//								for(QualityLine qualityLine : dbQualityLine) {
//									List<Inventory> inventoryList = inventoryService.getInventoryForDeliveryConfirmtion (outboundLine.getWarehouseId(),
//											outboundLine.getItemCode(), qualityLine.getPickPackBarCode(), BIN_CL_ID); //pack_bar_code
//									for(Inventory inventory : inventoryList) {
//										Double INV_QTY = inventory.getInventoryQuantity() - qualityLine.getQualityQty();
//
//										if (INV_QTY < 0) {
//											INV_QTY = 0D;
//										}
//
//										if (INV_QTY >= 0) {
//											inventory.setInventoryQuantity(INV_QTY);
//
//											// INV_QTY > 0 then, update Inventory Table
//											inventory = inventoryRepository.save(inventory);
//										}
//									}
//								}
//							} catch (Exception e) {
//								e.printStackTrace();
//								log.info("ERROR: Update QualityHeader & line error: [args] " + warehouseId  + "," + preOutboundNo  + "," + refDocNumber  + "," + partnerCode  + "," + 
//										outboundLine.getLineNumber()  + "," +  outboundLine.getItemCode());
//							}
//							
//							try {
//								// PREOUTBOUNDLINE
//								UpdatePreOutboundLine updatePreOutboundLine = new UpdatePreOutboundLine();
//								updatePreOutboundLine.setStatusId(59L);
//								PreOutboundLine updatedPreOutboundLine = preOutboundLineService.updatePreOutboundLine(warehouseId, refDocNumber,
//										preOutboundNo, partnerCode, loginUserID, updatePreOutboundLine);
//							} catch (Exception e) {
//								e.printStackTrace();
//								log.info("Update PreOutboundLine error: [args] " + warehouseId  + "," + preOutboundNo  + "," + refDocNumber  + "," + partnerCode );
//							}
//							
//							try {
//								// PREOUTBOUNDHEADER
//								UpdatePreOutboundHeader updatePreOutboundHeader = new UpdatePreOutboundHeader();
//								updatePreOutboundHeader.setStatusId(59L);
//								PreOutboundHeader updatedPreOutboundHeader = preOutboundHeaderService.updatePreOutboundHeader(warehouseId, refDocNumber, 
//										preOutboundNo, partnerCode, loginUserID, updatePreOutboundHeader);
//								log.info("updatedPreOutboundHeader updated : " + updatedPreOutboundHeader);
//							} catch (Exception e) {
//								e.printStackTrace();
//								log.info("Update PreOutboundHeader error: [args] " + warehouseId  + "," + preOutboundNo  + "," + refDocNumber  + "," + partnerCode );
//							}
//							
//							/*-------------------Inserting record in InventoryMovement-------------------------------------*/
//							Long BIN_CLASS_ID = 5L;
//							AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
//							StorageBin storageBin = mastersService.getStorageBin(outboundLine.getWarehouseId(), BIN_CLASS_ID, 
//									authTokenForMastersService.getAccess_token());
//							
//							String movementDocumentNo = outboundLine.getRefDocNumber();
//							String stBin = storageBin.getStorageBin();
//							String movementQtyValue = "N";
//							List<PickupLine> dbPickupLine = 
//									pickupLineService.getPickupLineForUpdateConfirmation (warehouseId, preOutboundNo, refDocNumber, partnerCode, outboundLine.getLineNumber(), outboundLine.getItemCode());
//							if(dbPickupLine != null) {
//								for(PickupLine pickupLine : dbPickupLine ){
//									InventoryMovement inventoryMovement = createInventoryMovement(pickupLine, movementDocumentNo, stBin,
//											movementQtyValue, loginUserID, true);
//									log.info("InventoryMovement created : " + inventoryMovement);
//								}
//							}
//						} catch (Exception e) {
//							log.info("Updating respective tables having Error : " + e.getLocalizedMessage());
//						}
//					}
//				} else {
//					String errorFromAXAPI = axapiResponse.getMessage();
//					throw new BadRequestException("Error from AX: " + errorFromAXAPI);
//				}
//			} else {
//				throw new BadRequestException("Order is not completely Processed.");
//			}
//		}
        //////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    }

    /**
     * ----------------------------------WALKAROO CHANGES---------------------------------------------------------------------
     *
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    @SuppressWarnings("unused")
    public List<OutboundLine> deliveryConfirmationV3_OLD(DeliveryConfirmationV3 deliveryConfirmationV3)
            throws IllegalAccessException, InvocationTargetException {
        try {
            Long STATUS_ID_59 = 59L;
            List<Long> statusId57 = Arrays.asList(57L);
            AuthToken authTokenForIDService = authTokenService.getIDMasterServiceAuthToken();

            List<String> orderNumbers = new ArrayList<>();
            AtomicReference<String> companyCodeV3 = new AtomicReference<>();
            AtomicReference<String> plantIdV3 = new AtomicReference<>();
            AtomicReference<String> languageIdV3 = new AtomicReference<>();
            AtomicReference<String> warehouseIdV3 = new AtomicReference<>();

            /*--------------------------------Inventory Updates---------------------------------------------------*/
            Long BIN_CL_ID_5 = 5L;
            Long BIN_CL_ID_1 = 1L;
            deliveryConfirmationV3.getLines().stream().forEach(deliveryLine -> {
                log.info("------deliveryLine----------> :" + deliveryLine);

                OutboundHeader outboundHeader = outboundHeaderService.getOutboundHeader(deliveryLine.getOutbound());
                String warehouseId = outboundHeader.getWarehouseId();
                String companyCode = outboundHeader.getCompanyCodeId();
                String languageId = outboundHeader.getLanguageId();
                String plantId = outboundHeader.getPlantId();
                String preOutboundNo = outboundHeader.getPreOutboundNo();
                String refDocNumber = outboundHeader.getRefDocNumber();
                String partnerCode = outboundHeader.getPartnerCode();

                companyCodeV3.set(companyCode);
                plantIdV3.set(plantId);
                languageIdV3.set(languageId);
                warehouseIdV3.set(warehouseId);
                orderNumbers.add(refDocNumber);

                outboundLineRepository.updateOutboundLineStatusV3(warehouseId, refDocNumber,
                        STATUS_ID_59, Double.valueOf(deliveryLine.getPickedQty()));
                log.info("OutboundLine updated ");

                statusDescription = stagingLineV2Repository.getStatusDescription(STATUS_ID_59, languageId);

                //----------------Outbound Header update----------------------------------------------------------------------------------------
//				outboundHeaderRepository.updateOutboundHeaderStatus(warehouseId, refDocNumber, STATUS_ID_59, new Date());
//				OutboundHeader isOrderConfirmedOutboundHeader = outboundHeaderService.getOutboundHeader(warehouseId,
//						preOutboundNo, refDocNumber);
//				log.info("OutboundHeader updated----1---> : " + isOrderConfirmedOutboundHeader.getRefDocNumber() + "---"
//						+ isOrderConfirmedOutboundHeader.getStatusId());

                //----------------Preoutbound Line----------------------------------------------------------------------------------------------
//				preOutboundLineRepository.updatePreOutboundLineStatus(warehouseId, refDocNumber, STATUS_ID_59);
//				log.info("PreOutbound Line updated");

                //----------------Preoutbound Header--------------------------------------------------------------------------------------------
//				StatusId idStatus = idmasterService.getStatus(STATUS_ID_59, languageId,
//						authTokenForIDService.getAccess_token());
//				preOutboundHeaderRepository.updatePreOutboundHeaderStatus(warehouseId, refDocNumber, STATUS_ID_59,
//						idStatus.getStatus());
//				log.info("PreOutbound Header updated");

                // BIN_CLASS_ID = 5
                InventoryV2 inventoryV2 = inventoryService.getInventoryV3(companyCode, plantId, languageId,
                        warehouseId, deliveryLine.getHuSerialNo(), deliveryLine.getSkuCode(), BIN_CL_ID_5);
                log.info("------inventoryV2-----B5----->" + inventoryV2);

                if (inventoryV2 != null && inventoryV2.getInventoryQuantity() > 0L) {
                    Double INV_QTY = inventoryV2.getInventoryQuantity() - deliveryLine.getPickedQty();
                    if (INV_QTY < 0) {
                        INV_QTY = 0D;
                    }

                    if (INV_QTY >= 0) {
                        inventoryV2.setInventoryQuantity(INV_QTY);
                        inventoryV2.setReferenceField4(round(INV_QTY));
                        inventoryV2 = inventoryRepository.save(inventoryV2);
                        log.info("---1--Inventory updated----B5-----> " + inventoryV2);
                    }
                } else if (inventoryV2 == null) {
                    // BIN_CLASS_ID = 1
                    InventoryV2 existingInventoryV2 = inventoryService.getInventoryV3(companyCode, plantId, languageId,
                            warehouseId, deliveryLine.getHuSerialNo(), deliveryLine.getSkuCode(), BIN_CL_ID_1);
                    Double INV_QTY = existingInventoryV2.getInventoryQuantity() - deliveryLine.getPickedQty();
                    if (INV_QTY < 0) {
                        INV_QTY = 0D;
                    }

                    if (INV_QTY >= 0) {
                        existingInventoryV2.setInventoryQuantity(INV_QTY);
                        existingInventoryV2 = inventoryRepository.save(existingInventoryV2);
                        log.info("-----Inventory updated----B1-----> " + existingInventoryV2);
                    }

                    List<PickupLineV2> pickupLines =
                            pickupLineService.getPickupLineV3(companyCode, plantId, languageId, warehouseId, preOutboundNo,
                                    refDocNumber, partnerCode, deliveryLine.getSkuCode());

                    InventoryV2 inventory2 = new InventoryV2();
                    BeanUtils.copyProperties(existingInventoryV2, inventory2, CommonUtils.getNullPropertyNames(existingInventoryV2));
                    String stockTypeDesc = getStockTypeDesc(companyCode, plantId, languageId, warehouseId, existingInventoryV2.getStockTypeId());
                    inventory2.setStockTypeDescription(stockTypeDesc);

                    INV_QTY = existingInventoryV2.getInventoryQuantity() + deliveryLine.getPickedQty();

                    inventory2.setInventoryQuantity(round(INV_QTY));
                    inventory2.setReferenceField4(round(INV_QTY));         //Allocated Qty is always 0 for BinClassId 3
                    log.info("INV_QTY---->TOT_QTY---->: " + INV_QTY + ", " + INV_QTY);


                    inventory2.setBinClassId(5L);
                    String palletCode = existingInventoryV2.getPalletCode();
                    String caseCode = existingInventoryV2.getCaseCode();

                    inventory2.setPackBarcodes(pickupLines.get(0).getPickedPackCode());

                    if (inventory2.getItemType() == null) {
                        IKeyValuePair itemType = getItemTypeAndDesc(companyCode, plantId, languageId, warehouseId, deliveryLine.getSkuCode());
                        if (itemType != null) {
                            inventory2.setItemType(itemType.getItemType());
                            inventory2.setItemTypeDescription(itemType.getItemTypeDescription());
                        }
                    }

                    inventory2.setExpiryDate(new Date());
                    inventory2.setCreatedOn(new Date());
                    inventory2.setUpdatedOn(new Date());
//                    inventory2.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 8));
                    InventoryV2 createdInventoryV2 = inventoryV2Repository.save(inventory2);
                    log.info("----existinginventory--createdInventoryV2--------> : " + createdInventoryV2);
                } else {
                    List<PickupLineV2> pickupLines =
                            pickupLineService.getPickupLineV3(companyCode, plantId, languageId, warehouseId, preOutboundNo,
                                    refDocNumber, partnerCode, deliveryLine.getSkuCode());
                    pickupLines.stream().forEach(p -> {
                        // Decreasing Inventory
                        InventoryV2 inventoryV2_B5 = inventoryService.getInventoryV3(companyCode, plantId, languageId,
                                warehouseId, p.getBarcodeId(), p.getItemCode(), BIN_CL_ID_5);
                        Double INV_QTY = inventoryV2_B5.getInventoryQuantity() - deliveryLine.getPickedQty();
                        if (INV_QTY < 0) {
                            INV_QTY = 0D;
                        }

                        if (INV_QTY >= 0) {
                            inventoryV2_B5.setInventoryQuantity(INV_QTY);
                            inventoryV2_B5 = inventoryRepository.save(inventoryV2_B5);
                            log.info("-----Inventory updated----B5-----> " + inventoryV2_B5);
                        }

                        // Increasing Inventory
                        InventoryV2 inventoryV2_B1 = inventoryService.getInventoryV3(companyCode, plantId, languageId,
                                warehouseId, p.getBarcodeId(), p.getItemCode(), p.getPickedStorageBin(), BIN_CL_ID_1);
                        if (INV_QTY < 0) {
                            INV_QTY = 0D;
                        }
                        INV_QTY = inventoryV2_B1.getInventoryQuantity() + deliveryLine.getPickedQty();

                        if (INV_QTY >= 0) {
                            inventoryV2_B1.setInventoryQuantity(INV_QTY);
                            inventoryV2_B1 = inventoryRepository.save(inventoryV2_B1);
                            log.info("-----Inventory updated----B1-----> " + inventoryV2_B1);
                        }
                    });
                }
            });
            log.info("Inventory updated");

            outboundHeaderV2Repository.updateOutboundLineStatusV3(companyCodeV3.get(), plantIdV3.get(), languageIdV3.get(), warehouseIdV3.get(),
                    orderNumbers, STATUS_ID_59, statusDescription);

            outboundHeaderV2Repository.updateOutboundHeaderStatusV3(companyCodeV3.get(), plantIdV3.get(), languageIdV3.get(), warehouseIdV3.get(),
                    orderNumbers, STATUS_ID_59, statusDescription);

            outboundHeaderV2Repository.updatePreOutboundHeaderStatusV3(companyCodeV3.get(), plantIdV3.get(), languageIdV3.get(), warehouseIdV3.get(),
                    orderNumbers, STATUS_ID_59, statusDescription);

            outboundHeaderV2Repository.updatePreoutboundLineStatusV3(companyCodeV3.get(), plantIdV3.get(), languageIdV3.get(), warehouseIdV3.get(),
                    orderNumbers, STATUS_ID_59, statusDescription);
            log.info("All status updated");

        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
        return null;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param loginUserID
     * @param updateOutboundLine
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public OutboundLine updateOutboundLine(String warehouseId, String preOutboundNo, String refDocNumber,
                                           String partnerCode, Long lineNumber, String itemCode, String loginUserID, UpdateOutboundLine updateOutboundLine)
            throws IllegalAccessException, InvocationTargetException {
        OutboundLine outboundLine = getOutboundLine(warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode);
        BeanUtils.copyProperties(updateOutboundLine, outboundLine, CommonUtils.getNullPropertyNames(updateOutboundLine));
        outboundLine.setUpdatedBy(loginUserID);
        outboundLine.setUpdatedOn(new Date());
        outboundLineRepository.save(outboundLine);
        return outboundLine;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param loginUserID
     * @param updateOutboundLine
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public List<OutboundLine> updateOutboundLine(String warehouseId, String preOutboundNo, String refDocNumber,
                                                 String partnerCode, String loginUserID, UpdateOutboundLine updateOutboundLine)
            throws IllegalAccessException, InvocationTargetException {
        List<OutboundLine> outboundLines = getOutboundLine(warehouseId, preOutboundNo, refDocNumber, partnerCode);
        for (OutboundLine outboundLine : outboundLines) {
            BeanUtils.copyProperties(updateOutboundLine, outboundLine, CommonUtils.getNullPropertyNames(updateOutboundLine));
            outboundLine.setUpdatedBy(loginUserID);
            outboundLine.setUpdatedOn(new Date());
            outboundLineRepository.save(outboundLine);
        }
        return outboundLines;
    }

    /**
     * deleteOutboundLine
     *
     * @param loginUserID
     * @param lineNumber
     */
    public void deleteOutboundLine(String warehouseId, String preOutboundNo, String refDocNumber, String partnerCode, Long lineNumber,
                                   String itemCode, String loginUserID) {
        OutboundLine outboundLine = getOutboundLine(warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode);
        if (outboundLine != null) {
            outboundLine.setDeletionIndicator(1L);
            outboundLine.setUpdatedBy(loginUserID);
            outboundLineRepository.save(outboundLine);
        } else {
            throw new EntityNotFoundException("Error in deleting Id: " + lineNumber);
        }
    }

    /**
     * @param refDocNumber
     * @param itemCode
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    @Transactional(rollbackFor = {Exception.class, Throwable.class})
    public List<OutboundReversal> doReversal(String refDocNumber, String itemCode, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        List<OutboundLine> outboundLineList =
                outboundLineRepository.findByRefDocNumberAndItemCodeAndDeletionIndicator(refDocNumber, itemCode, 0L);
        log.info("outboundLineList---------> : " + outboundLineList);

        List<OutboundReversal> outboundReversalList = new ArrayList<>();
        for (OutboundLine outboundLine : outboundLineList) {
            Warehouse warehouse = getWarehouse(outboundLine.getWarehouseId());
            /*--------------STEP 1-------------------------------------*/
            // If STATUS_ID = 57 - Reversal of QC/Picking confirmation
            if (outboundLine.getStatusId() == 57L) {
                //Get current status id for inventory update
                Long outboundLineStatusIdBeforeUpdate = outboundLine.getStatusId();

                outboundLine.setDeliveryQty(0D);
                outboundLine.setReversedBy(loginUserID);
                outboundLine.setReversedOn(new Date());
                outboundLine.setStatusId(47L);
                outboundLine = outboundLineRepository.save(outboundLine);
                log.info("outboundLine updated : " + outboundLine);

                /*--------------STEP 2-------------------------------------
                 * Pass WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values fetched
                 * from OUTBOUNDHEADER and OUTBOUNDLINE table into QCLINE table  and update STATUS_ID = 56
                 */
                List<QualityLine> qualityLine = qualityLineService.deleteQualityLineForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), loginUserID);
                log.info("QualityLine----------Deleted-------> : " + qualityLine);

                List<OutboundLineInterim> outboundLineInterim = qualityLineService.deleteOutboundLineInterimForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), loginUserID);
                log.info("OutboundLineInterim----------Deleted-------> : " + outboundLineInterim);

                if (qualityLine != null && qualityLine.size() > 0) {
                    for (QualityLine qualityLineData : qualityLine) {
                        List<QualityHeader> qualityHeader = qualityHeaderService.deleteQualityHeaderForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), refDocNumber,
                                qualityLineData.getQualityInspectionNo(), qualityLineData.getActualHeNo(), loginUserID);
                        log.info("QualityHeader----------Deleted-------> : " + qualityHeader);
                    }
                }

                /*---------------STEP 3------------------------------------
                 * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from QCLINE table and
                 * pass the keys in PICKUPLINE table  and update STATUS_ID = 53
                 */
                // HAREESH 06/09/2022 change from single line delete to multiple line delete since there maybe be multiple records for same parameter
                List<PickupLine> pickupLineList = pickupLineService.deletePickupLineForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), loginUserID);
                log.info("PickupLine----------Deleted-------> : ");

                /*---------------STEP 3.1-----Inventory update-------------------------------
                 * Pass WH_ID/_ITM_CODE/ST_BIN of BIN_CLASS_ID=5/PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE
                 * in INVENTORY table and update INV_QTY as (INV_QTY - DLV_QTY ) and
                 * delete the record if INV_QTY = 0 (Update 1)
                 */
                if (pickupLineList != null && !pickupLineList.isEmpty()) {
                    for (PickupLine pickupLine : pickupLineList) {
                        Inventory inventory = updateInventory1(pickupLine, outboundLineStatusIdBeforeUpdate);

                        //Get pickupheader for inventory update
                        List<PickupHeader> pickupHeader = pickupHeaderService.getPickupHeaderForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode());
                        log.info("get pickupHeader : " + pickupHeader);

                        /*---------------STEP 5-----OrderManagement update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPHEADER table
                         * and pass the keys in ORDERMANAGEMENTLINE table and update STATUS_ID as 47
                         */
                        // HAREESH 07/09/2022 change from single line get to multiple line get since there maybe be multiple records for same parameter
                        if (pickupHeader != null) {
                            for (PickupHeader pickupHeaderData : pickupHeader) {
                                List<OrderManagementLine> orderManagementLine = updateOrderManagementLineForReversal(pickupHeaderData, loginUserID);
                                log.info("orderManagementLine updated : " + orderManagementLine);
                            }

                        }

                        /*---------------STEP 3.2-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN from PICK_ST_BIN /PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE
                         * in INVENTORY table and update INV_QTY as (INV_QTY + DLV_QTY ) - (Update 2)
                         */
                        if (inventory != null) {
                            inventory = inventoryService.getInventory(pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(),
                                    pickupLine.getItemCode(), pickupLine.getPickedStorageBin());

                            // HAREESH -28-08-2022 change to update allocated qty
                            if (inventory != null && pickupHeader != null) {
//								for (PickupHeader pickupHeaderData : pickupHeader) {
//									Double ALLOC_QTY = (inventory.getAllocatedQuantity() != null ? inventory.getAllocatedQuantity() : 0) + (pickupHeaderData.getPickToQty() != null ? pickupHeaderData.getPickToQty() : 0);
//									inventory.setAllocatedQuantity(ALLOC_QTY);
                                Double INV_QTY = inventory.getInventoryQuantity() + pickupLine.getPickConfirmQty();
                                inventory.setInventoryQuantity(INV_QTY);
                                inventory = inventoryRepository.save(inventory);
                                log.info("inventory updated : " + inventory);
//								}
                            }
                        }


                        /*------------------------Record insertion in Outbound Reversal table----------------------------*/
                        /////////RECORD-1/////////////////////////////////////////////////////////////////////////////////
                        for (QualityLine qualityLineData : qualityLine) {
                            String reversalType = "QUALITY";
                            Double reversedQty = qualityLineData.getQualityQty();
                            OutboundReversal createdOutboundReversal = createOutboundReversal(warehouse, reversalType, refDocNumber,
                                    outboundLine.getPartnerCode(), itemCode, qualityLineData.getPickPackBarCode(), reversedQty,
                                    60L, loginUserID);
                            outboundReversalList.add(createdOutboundReversal);

                            /////////RECORD-2/////////////////////////////////////////////////////////////////////////////////
                            reversalType = "PICKING";
                            reversedQty = pickupLine.getPickConfirmQty();
                            createdOutboundReversal = createOutboundReversal(warehouse, reversalType, refDocNumber,
                                    outboundLine.getPartnerCode(), itemCode, qualityLineData.getPickPackBarCode(), reversedQty,
                                    outboundLine.getStatusId(), loginUserID);
                            outboundReversalList.add(createdOutboundReversal);
                        }

                        /*-----------------------InventoryMovement----------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 1-----------------------
                        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
                        Long BIN_CLASS_ID = 5L;
                        StorageBin storageBin = mastersService.getStorageBin(outboundLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
                        String movementDocumentNo = outboundLine.getDeliveryOrderNo();
                        String stBin = storageBin.getStorageBin();
                        String movementQtyValue = "N";
                        InventoryMovement inventoryMovement = createInventoryMovement(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 1-->: " + inventoryMovement);

                        /*----------------------UPDATE-2------------------------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 2-----------------------
                        movementDocumentNo = pickupLine.getPickupNumber();
                        stBin = pickupLine.getPickedStorageBin();
                        movementQtyValue = "P";
                        inventoryMovement = createInventoryMovement(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 2-->: " + inventoryMovement);
                    }

                    //Delete pickupheader after inventory update
                    for (PickupLine pickupLine : pickupLineList) {
                        /*---------------STEP 4-----PickupHeader update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPLINE table
                         * and pass the keys in PICKUPHEADER table and Delete PickUpHeader
                         */
                        List<PickupHeader> pickupHeader = pickupHeaderService.deletePickupHeaderForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode(), loginUserID);
                        log.info("pickupHeader deleted : " + pickupHeader);
                    }
                }
            }

            /*-----------------------------Next Process----------------------------------------------------------*/
            // If STATUS_ID = 50 - Reversal of Picking Confirmation
            // HAREESH 27-08-2022 added status id 51
            if (outboundLine.getStatusId() == 50L || outboundLine.getStatusId() == 51L) {
                /*----------------------STEP 1------------------------------------------------
                 * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from OUTBOUNDLINE table and
                 * pass the keys in PICKUPLINE table and update STATUS_ID=53 and Delete the record
                 */
                // HAREESH 25/11/2022 update outboundline
                //Get current status id for inventory update
                Long outboundLineStatusIdBeforeUpdate = outboundLine.getStatusId();
                outboundLine.setStatusId(47L);
                outboundLine = outboundLineRepository.save(outboundLine);
                log.info("outboundLine updated : " + outboundLine);

                // HAREESH 07/09/2022 change from single line delete to multiple line delete since there maybe be multiple records for same parameter
                List<PickupLine> pickupLineList = pickupLineService.deletePickupLineForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), loginUserID);
                if (pickupLineList != null && !pickupLineList.isEmpty()) {
                    for (PickupLine pickupLine : pickupLineList) {

                        //get pickup header
                        List<PickupHeader> pickupHeader = pickupHeaderService.getPickupHeaderForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode());
                        log.info("get pickupHeader : " + pickupHeader);

                        List<QualityLine> qualityLine = qualityLineService.deleteQualityLineForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                                outboundLine.getItemCode(), loginUserID);
                        log.info("QualityLine----------Deleted-------> : " + qualityLine);

                        // DELETE QUALITY_HEADER
                        List<QualityHeader> dbQualityHeader = qualityHeaderService.getInitialQualityHeaderForReversal(outboundLine.getWarehouseId(),
                                outboundLine.getPreOutboundNo(), outboundLine.getRefDocNumber(), pickupLine.getPickupNumber(), outboundLine.getPartnerCode());
                        if (dbQualityHeader != null && dbQualityHeader.size() > 0) {
                            for (QualityHeader qualityHeaderData : dbQualityHeader) {
                                QualityHeader qualityHeader = qualityHeaderService.deleteQualityHeader(outboundLine.getWarehouseId(),
                                        outboundLine.getPreOutboundNo(), refDocNumber, qualityHeaderData.getQualityInspectionNo(),
                                        qualityHeaderData.getActualHeNo(), loginUserID);
                                log.info("QualityHeader----------Deleted-------> : " + qualityHeader);
                            }
                        }

                        /*---------------STEP 3-----OrderManagementLine update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPHEADER table and
                         * pass the keys in ORDERMANAGEMENTLINE table  and update STATUS_ID as 47
                         */
                        // HAREESH 07/09/2022 change from single line get to multiple line get since there maybe be multiple records for same parameter
                        if (pickupHeader != null) {
                            for (PickupHeader pickupHeaderData : pickupHeader) {
                                List<OrderManagementLine> orderManagementLine = updateOrderManagementLineForReversal(pickupHeaderData, loginUserID);
                                log.info("orderManagementLine updated : " + orderManagementLine);
                            }
                        }

                        /*---------------STEP 3.1-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN of BIN_CLASS_ID=4/PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE in
                         * INVENTORY table and update INV_QTY as (INV_QTY - PICK_CNF_QTY ) and
                         * delete the record If INV_QTY = 0 - (Update 1)
                         */
                        updateInventory1(pickupLine, outboundLineStatusIdBeforeUpdate);

                        /*---------------STEP 3.2-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN from PICK_ST_BIN/PACK_BARCODE from PICK_PACK_BARCODE of PICKUPLINE in
                         * INVENTORY table and update INV_QTY as (INV_QTY + PICK_CNF_QTY )- (Update 2)
                         */
                        Inventory inventory = inventoryService.getInventory(pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(),
                                pickupLine.getItemCode(), pickupLine.getPickedStorageBin());

                        if (inventory != null) {
                            // HAREESH -28-08-2022 change to update allocated qty
                            Double INV_QTY = (inventory.getInventoryQuantity() != null ? inventory.getInventoryQuantity() : 0) + (pickupLine.getPickConfirmQty() != null ? pickupLine.getPickConfirmQty() : 0);
                            if (INV_QTY < 0) {
                                log.info("inventory qty calculated is less than 0: " + INV_QTY);
                                INV_QTY = Double.valueOf(0);
                            }
                            inventory.setInventoryQuantity(INV_QTY);
                            inventory = inventoryRepository.save(inventory);
                            log.info("inventory updated : " + inventory);
                        }

                        /*------------------------Record insertion in Outbound Reversal table----------------------------*/
                        /////////RECORD-1/////////////////////////////////////////////////////////////////////////////////
                        String reversalType = "PICKING";
                        Double reversedQty = pickupLine.getPickConfirmQty();
                        OutboundReversal createdOutboundReversal = createOutboundReversal(warehouse, reversalType, refDocNumber, outboundLine.getPartnerCode(), itemCode,
                                pickupLine.getPickedPackCode(), reversedQty, outboundLine.getStatusId(), loginUserID);
                        outboundReversalList.add(createdOutboundReversal);
                        /****************************************************************************/

                        /*-----------------------InventoryMovement----------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 1-----------------------
                        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
                        Long BIN_CLASS_ID = 4L;
                        StorageBin storageBin = mastersService.getStorageBin(outboundLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());

                        String movementDocumentNo = pickupLine.getRefDocNumber();
                        String stBin = storageBin.getStorageBin();
                        String movementQtyValue = "N";
                        InventoryMovement inventoryMovement = createInventoryMovement(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 1-->: " + inventoryMovement);

                        /*----------------------UPDATE-2------------------------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 2-----------------------
                        movementDocumentNo = pickupLine.getPickupNumber();
                        stBin = pickupLine.getPickedStorageBin();
                        movementQtyValue = "P";
                        inventoryMovement = createInventoryMovement(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 2-->: " + inventoryMovement);
                    }

                    //Delete pickupheader after inventory update
                    for (PickupLine pickupLine : pickupLineList) {
                        List<PickupHeader> pickupHeader = pickupHeaderService.deletePickupHeaderForReversal(outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode(), loginUserID);
                        log.info("pickupHeader deleted : " + pickupHeader);
                    }
                }
            }
        }

        return outboundReversalList;
    }

    /**
     * @param pickupLine
     * @param movementDocumentNo
     * @param storageBin
     * @param movementQtyValue
     * @param loginUserID
     * @param isFromDelivery
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
//	private InventoryMovement createInventoryMovement (PickupLine pickupLine, 
//			String movementDocumentNo, String storageBin, String movementQtyValue, String loginUserID, boolean isFromDelivery ) 
//					throws IllegalAccessException, InvocationTargetException {
//		// Flag "isFromDelivery" is not used anywhere. 
//		AddInventoryMovement inventoryMovement = new AddInventoryMovement();
//		BeanUtils.copyProperties(pickupLine, inventoryMovement, CommonUtils.getNullPropertyNames(pickupLine));
//		
//		// MVT_TYP_ID
//		inventoryMovement.setMovementType(3L);
//		
//		// SUB_MVT_TYP_ID
//		inventoryMovement.setSubmovementType(5L);
//		
//		// PACK_BARCODE
//		inventoryMovement.setPackBarcodes(pickupLine.getPickedPackCode());
//		
//		// VAR_ID
//		inventoryMovement.setVariantCode(1L);
//		
//		// VAR_SUB_ID
//		inventoryMovement.setVariantSubCode("1");
//		
//		// STR_MTD
//		inventoryMovement.setStorageMethod("1");
//		
//		// STR_NO
//		inventoryMovement.setBatchSerialNumber("1");
//		
//		// MVT_DOC_NO
//		inventoryMovement.setMovementDocumentNo(movementDocumentNo);
//		
//		// ST_BIN
//		inventoryMovement.setStorageBin(storageBin);
//		
//		// MVT_QTY_VAL
//		inventoryMovement.setMovementQtyValue(movementQtyValue);
//		
//		// MVT_QTY
//		inventoryMovement.setMovementQty(pickupLine.getPickConfirmQty());
//		
//		// MVT_UOM
//		inventoryMovement.setInventoryUom(pickupLine.getPickUom());
//		
//		// BAL_OH_QTY
//		// PASS WH_ID/ITM_CODE/BIN_CL_ID and sum the INV_QTY for all selected inventory
//		List<Inventory> inventoryList = 
//				inventoryService.getInventory (pickupLine.getWarehouseId(), pickupLine.getItemCode(), 1L);
//		double sumOfInvQty = inventoryList.stream().mapToDouble(a->a.getInventoryQuantity()).sum();
//		inventoryMovement.setBalanceOHQty(sumOfInvQty);
//	
//		// IM_CTD_BY
//		inventoryMovement.setCreatedBy(pickupLine.getPickupConfirmedBy());
//		
//		// IM_CTD_ON
//		inventoryMovement.setCreatedOn(pickupLine.getPickupCreatedOn());
//
//		InventoryMovement createdInventoryMovement = 
//				inventoryMovementService.createInventoryMovement(inventoryMovement, loginUserID);
//		return createdInventoryMovement;
//	}
    private InventoryMovement createInventoryMovement(PickupLine pickupLine,
                                                      String movementDocumentNo, String storageBin, String movementQtyValue, String loginUserID, boolean isFromDelivery)
            throws IllegalAccessException, InvocationTargetException {
        // Flag "isFromDelivery" is not used anywhere.
        InventoryMovement inventoryMovement = new InventoryMovement();
        BeanUtils.copyProperties(pickupLine, inventoryMovement, CommonUtils.getNullPropertyNames(pickupLine));

        // MVT_TYP_ID
        inventoryMovement.setMovementType(3L);

        // SUB_MVT_TYP_ID
        inventoryMovement.setSubmovementType(5L);

        // PACK_BARCODE
        inventoryMovement.setPackBarcodes(pickupLine.getPickedPackCode());

        // VAR_ID
        inventoryMovement.setVariantCode(1L);

        // VAR_SUB_ID
        inventoryMovement.setVariantSubCode("1");

        // STR_MTD
        inventoryMovement.setStorageMethod("1");

        // STR_NO
        inventoryMovement.setBatchSerialNumber("1");

        // MVT_DOC_NO
        inventoryMovement.setMovementDocumentNo(movementDocumentNo);

        // ST_BIN
        inventoryMovement.setStorageBin(storageBin);

        // MVT_QTY_VAL
        inventoryMovement.setMovementQtyValue(movementQtyValue);

        // MVT_QTY
        inventoryMovement.setMovementQty(pickupLine.getPickConfirmQty());

        // MVT_UOM
        inventoryMovement.setInventoryUom(pickupLine.getPickUom());

        // BAL_OH_QTY
        Double sumOfInvQty = inventoryService.getInventoryQtyCount(pickupLine.getWarehouseId(), pickupLine.getItemCode());
        inventoryMovement.setBalanceOHQty(sumOfInvQty);

        // IM_CTD_BY
        inventoryMovement.setCreatedBy(pickupLine.getPickupConfirmedBy());

        // IM_CTD_ON
        inventoryMovement.setCreatedOn(pickupLine.getPickupCreatedOn());

        return inventoryMovement;
    }

    /**
     * @param warehouse
     * @param reversalType
     * @param refDocNumber
     * @param partnerCode
     * @param itemCode
     * @param packBarcode
     * @param reversedQty
     * @param statusId
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    private OutboundReversal createOutboundReversal(Warehouse warehouse, String reversalType, String refDocNumber,
                                                    String partnerCode, String itemCode, String packBarcode, Double reversedQty, Long statusId,
                                                    String loginUserID) throws IllegalAccessException, InvocationTargetException {
        AuthToken idmasterAuthToken = authTokenService.getIDMasterServiceAuthToken();
        StatusId idStatus = idmasterService.getStatus(47L, warehouse.getWarehouseId(), idmasterAuthToken.getAccess_token());
        AddOutboundReversal newOutboundReversal = new AddOutboundReversal();

        // LANG_ID
        newOutboundReversal.setLanguageId(warehouse.getLanguageId());

        // C_ID - C_ID of the selected REF_DOC_NO
        newOutboundReversal.setCompanyCodeId(warehouse.getCompanyCode());

        // PLANT_ID
        newOutboundReversal.setPlantId(warehouse.getPlantId());

        // WH_ID
        newOutboundReversal.setWarehouseId(warehouse.getWarehouseId());

        // OB_REVERSAL_NO
        /*
         * Pass WH_ID - User logged in WH_ID and NUM_RAN_CODE = 13  in NUMBERRANGE table and
         * fetch NUM_RAN_CURRENT value of FISCALYEAR=CURRENT YEAR and add +1 and insert
         */
        long NUM_RAN_CODE = 13;
        String OB_REVERSAL_NO = getNextRangeNumber(NUM_RAN_CODE, warehouse.getWarehouseId());
        newOutboundReversal.setOutboundReversalNo(OB_REVERSAL_NO);

        // REVERSAL_TYPE
        newOutboundReversal.setReversalType(reversalType);

        // REF_DOC_NO
        newOutboundReversal.setRefDocNumber(refDocNumber);

        // PARTNER_CODE
        newOutboundReversal.setPartnerCode(partnerCode);

        // ITM_CODE
        newOutboundReversal.setItemCode(itemCode);

        // PACK_BARCODE
        newOutboundReversal.setPackBarcode(packBarcode);

        // REV_QTY
        newOutboundReversal.setReversedQty(reversedQty);

        // STATUS_ID
        newOutboundReversal.setStatusId(statusId);
        newOutboundReversal.setReferenceField10(idStatus.getStatus());

        OutboundReversal outboundReversal =
                outboundReversalService.createOutboundReversal(newOutboundReversal, loginUserID);
        log.info("OutboundReversal created : " + outboundReversal);
        return outboundReversal;
    }


    /**
     * @param pickupHeader
     * @param loginUserID
     * @return
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    private OrderManagementLine updateOrderManagementLine(PickupHeader pickupHeader, String loginUserID) throws IllegalAccessException, InvocationTargetException {
        UpdateOrderManagementLine updateOrderManagementLine = new UpdateOrderManagementLine();
        updateOrderManagementLine.setPickupNumber(null);
        updateOrderManagementLine.setStatusId(43L);

        //HAREESH - 27-08-2022 pickup number null update was reflected due to bean util null property ignore , so wrote the method here and manually set pickupnumber to null
//		OrderManagementLine orderManagementLine = orderManagementLineService.updateOrderManagementLine(pickupHeader.getWarehouseId(), pickupHeader.getPreOutboundNo(),
//				pickupHeader.getRefDocNumber(), pickupHeader.getPartnerCode(), pickupHeader.getLineNumber(),
//				pickupHeader.getItemCode(), loginUserID, updateOrderManagementLine);

        List<OrderManagementLine> dbOrderManagementLines = orderManagementLineService.getOrderManagementLine(pickupHeader.getWarehouseId(), pickupHeader.getPreOutboundNo(),
                pickupHeader.getRefDocNumber(), pickupHeader.getPartnerCode(), pickupHeader.getLineNumber(), pickupHeader.getItemCode());
        OrderManagementLine updatedOrderManagementLine = null;
        for (OrderManagementLine dbOrderManagementLine : dbOrderManagementLines) {
            BeanUtils.copyProperties(updateOrderManagementLine, dbOrderManagementLine, CommonUtils.getNullPropertyNames(updateOrderManagementLine));
            dbOrderManagementLine.setPickupUpdatedBy(loginUserID);
            dbOrderManagementLine.setPickupNumber(null);
            dbOrderManagementLine.setStatusId(43L);
            dbOrderManagementLine.setPickupUpdatedOn(new Date());
            updatedOrderManagementLine = orderManagementLineRepository.save(dbOrderManagementLine);
            log.info("OrderManagementLine updated : " + updatedOrderManagementLine);
        }
        return updatedOrderManagementLine;
    }

    /**
     * @param pickupHeader
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    private List<OrderManagementLine> updateOrderManagementLineForReversal(PickupHeader pickupHeader, String loginUserID) throws IllegalAccessException, InvocationTargetException {
        //HAREESH - 27-08-2022 pickup number null update was reflected due to bean util null property ignore , so wrote the method here and manually set pickupnumber to null

        List<OrderManagementLine> dbOrderManagementLine = orderManagementLineService.getListOrderManagementLine(pickupHeader.getWarehouseId(), pickupHeader.getPreOutboundNo(),
                pickupHeader.getRefDocNumber(), pickupHeader.getPartnerCode(), pickupHeader.getLineNumber(),
                pickupHeader.getItemCode());
        AuthToken idmasterAuthToken = authTokenService.getIDMasterServiceAuthToken();
        StatusId idStatus = idmasterService.getStatus(47L, pickupHeader.getWarehouseId(), idmasterAuthToken.getAccess_token());
        if (dbOrderManagementLine != null && !dbOrderManagementLine.isEmpty()) {
            List<OrderManagementLine> orderManagementLineList = new ArrayList<>();
            dbOrderManagementLine.forEach(data -> {
                data.setPickupUpdatedBy(loginUserID);
                data.setPickupNumber(null);
                data.setAllocatedQty(0D);                        // HAREESH 25/11/2022
                data.setStatusId(47L);
                data.setReferenceField7(idStatus.getStatus());    // ref_field_7
                data.setPickupUpdatedOn(new Date());
                orderManagementLineList.add(data);
            });

            List<OrderManagementLine> orderManagementLine = orderManagementLineRepository.saveAll(orderManagementLineList);
            log.info("OrderManagementLine updated : " + orderManagementLine);
            if (orderManagementLine.size() > 1) {
                log.info("Delete OrderManagementLines if more that one line : ");
                int i = 0;
                List<OrderManagementLine> deleteOrderManagementLineList = new ArrayList<>();
                for (OrderManagementLine line : orderManagementLine) {
                    if (i != 0) {
                        line.setDeletionIndicator(1L);
                        deleteOrderManagementLineList.add(line);
                    }
                    i++;
                }
                log.info("OrderManagementLines for delete : " + deleteOrderManagementLineList);
                orderManagementLineRepository.saveAll(deleteOrderManagementLineList);
                log.info("OrderManagementLines deleted : ");
            }
            return orderManagementLine;
        } else {
            return null;
        }
    }

    /**
     * @param pickupLine
     * @param loginUserID
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    private PickupHeader updatePickupHeader(PickupLine pickupLine, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        UpdatePickupHeader updatePickupHeader = new UpdatePickupHeader();
        updatePickupHeader.setStatusId(53L);
        PickupHeader pickupHeader = pickupHeaderService.updatePickupHeader(pickupLine.getWarehouseId(),
                pickupLine.getPreOutboundNo(), pickupLine.getRefDocNumber(), pickupLine.getPartnerCode(),
                pickupLine.getPickupNumber(), pickupLine.getLineNumber(), pickupLine.getItemCode(),
                loginUserID, updatePickupHeader);
        log.info("pickupHeader updated : " + pickupHeader);
        return pickupHeader;
    }

    /**
     * @param pickupLine
     * @param
     * @return
     */
    private Inventory updateInventory1(PickupLine pickupLine, Long statusId) {
        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        Long BIN_CLASS_ID = 5L;
        if (statusId == 50L) {
            BIN_CLASS_ID = 4L;
        }
        StorageBin storageBin = mastersService.getStorageBin(pickupLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
        Inventory inventory = inventoryService.getInventory(pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(),
                pickupLine.getItemCode(), storageBin.getStorageBin());
        if (inventory != null) {
            Double INV_QTY = inventory.getInventoryQuantity() - pickupLine.getPickConfirmQty();
            inventory.setInventoryQuantity(INV_QTY);

            // INV_QTY > 0 then, update Inventory Table
            inventory = inventoryRepository.save(inventory);
            log.info("Inventory updated : " + inventory);

            if (INV_QTY == 0) {
//			[Prod Fix: 28-06] - Discussed to comment delete Inventory operation to avoid unwanted delete of Inventory
//			inventoryRepository.delete(inventory);
                log.info("inventory record is deleted...");
            }
        }
        return inventory;
    }

    /*--------------------------------------OUTBOUND---------------------------------------------*/

    /**
     * InterwarehouseShipment API
     *
     * @param confirmedOutboundHeader
     * @param confirmedOutboundLines
     * @return
     */
//    private AXApiResponse postInterwarehouseShipment(OutboundHeader confirmedOutboundHeader,
//                                                     List<OutboundLine> confirmedOutboundLines) {
//        InterWarehouseShipmentHeader toHeader = new InterWarehouseShipmentHeader();
//        toHeader.setTransferOrderNumber(confirmedOutboundHeader.getRefDocNumber());    // REF_DOC_NO
//
//        List<InterWarehouseShipmentLine> toLines = new ArrayList<>();
//        for (OutboundLine confirmedOutboundLine : confirmedOutboundLines) {
//            log.info("DLV_QTY : " + confirmedOutboundLine.getDeliveryQty());
//            log.info("ReferenceField2 : " + confirmedOutboundLine.getReferenceField2());
//
//            if (confirmedOutboundLine.getDeliveryQty() != null && confirmedOutboundLine.getDeliveryQty() > 0) {
//                confirmedOutboundLine.setDeliveryConfirmedOn(new Date());
//                InterWarehouseShipmentLine iwhShipmentLine = new InterWarehouseShipmentLine();
//
//                // SKU	<-	ITM_CODE
//                iwhShipmentLine.setSku(confirmedOutboundLine.getItemCode());
//
//                // SKU description	<- ITEM_TEXT
//                iwhShipmentLine.setSkuDescription(confirmedOutboundLine.getDescription());
//
//                // Line reference	<-	IB_LINE_NO
//                iwhShipmentLine.setLineReference(confirmedOutboundLine.getLineNumber());
//
//                // Ordered Qty	<- ORD_QTY
//                iwhShipmentLine.setOrderedQty(confirmedOutboundLine.getOrderQty());
//
//                // Shipped Qty	<-	DLV_QTY
//                iwhShipmentLine.setShippedQty(confirmedOutboundLine.getDeliveryQty());
//
//                // Delivery Date <-	DLV_CNF_ON
//                String date = DateUtils.date2String_MMDDYYYY(confirmedOutboundLine.getDeliveryConfirmedOn());
//                iwhShipmentLine.setDeliveryDate(date);
//
//                // FromWhsID	<-	WH_ID
//                iwhShipmentLine.setFromWhsID(confirmedOutboundLine.getWarehouseId());
//
//                // ToWhsID	<-	PARTNER_CODE
//                iwhShipmentLine.setToWhsID(confirmedOutboundLine.getPartnerCode());
//
//                toLines.add(iwhShipmentLine);
//            }
//        }
//
//        InterWarehouseShipment interWarehouseShipment = new InterWarehouseShipment();
//        interWarehouseShipment.setToHeader(toHeader);
//        interWarehouseShipment.setToLines(toLines);
//        log.info("InterWarehouseShipment : " + interWarehouseShipment);
//
//        /*
//         * Posting to AX_API
//         */
//        AXAuthToken authToken = authTokenService.generateAXOAuthToken();
//        AXApiResponse apiResponse = warehouseService.postInterWarehouseShipmentConfirmation(interWarehouseShipment,
//                authToken.getAccess_token());
//        log.info("apiResponse : " + apiResponse);
//
//        // Capture the AXResponse in Table
//        IntegrationApiResponse response = new IntegrationApiResponse();
//        response.setOrderNumber(toHeader.getTransferOrderNumber());
//        response.setOrderType("OUTBOUND");
//        response.setOrderTypeId(confirmedOutboundHeader.getOutboundOrderTypeId());
//        response.setResponseCode(apiResponse.getStatusCode());
//        response.setResponseText(apiResponse.getMessage());
//        response.setApiUrl(propertiesConfig.getAxapiServiceIWHouseShipmentUrl());
//        response.setTransDate(new Date());
//
//        integrationApiResponseRepository.save(response);
//        return apiResponse;
//    }

    /**
     * Do not send ITM_CODE values where DLV_QTY = 0 or REF_FIELD_2 is Not Null to MS Dynamics system
     *
     * @param confirmedOutboundHeader
     * @param confirmedOutboundLines
     * @return
     */
//    private AXApiResponse postShipment(OutboundHeader confirmedOutboundHeader, List<OutboundLine> confirmedOutboundLines) {
//        ShipmentHeader toHeader = new ShipmentHeader();
//        toHeader.setTransferOrderNumber(confirmedOutboundHeader.getRefDocNumber());    // REF_DOC_NO
//
//        log.info("confirmedOutboundLines--------------> :  " + confirmedOutboundLines);
//        List<ShipmentLine> toLines = new ArrayList<>();
//        for (OutboundLine confirmedOutboundLine : confirmedOutboundLines) {
//
//            log.info("DLV_QTY : " + confirmedOutboundLine.getDeliveryQty());
//            log.info("ReferenceField2 : " + confirmedOutboundLine.getReferenceField2());
//
//            if (confirmedOutboundLine.getDeliveryQty() != null && confirmedOutboundLine.getDeliveryQty() > 0) {
//                confirmedOutboundLine.setDeliveryConfirmedOn(new Date());
//                ShipmentLine shipmentLine = new ShipmentLine();
//
//                // SKU	<-	ITM_CODE
//                shipmentLine.setSku(confirmedOutboundLine.getItemCode());
//
//                // SKU description	<- ITEM_TEXT
//                shipmentLine.setSkuDescription(confirmedOutboundLine.getDescription());
//
//                // Line reference	<-	IB_LINE_NO
//                shipmentLine.setLineReference(confirmedOutboundLine.getLineNumber());
//
//                // Ordered Qty	<- ORD_QTY
//                shipmentLine.setOrderedQty(confirmedOutboundLine.getOrderQty());
//
//                // Shipped Qty	<-	DLV_QTY
//                shipmentLine.setShippedQty(confirmedOutboundLine.getDeliveryQty());
//
//                // Delivery Date <-	DLV_CNF_ON
//                String date = DateUtils.date2String_MMDDYYYY(confirmedOutboundLine.getDeliveryConfirmedOn());
//                shipmentLine.setDeliveryDate(date);
//
//                // Store ID <-	PARTNER_CODE
//                shipmentLine.setStoreId(confirmedOutboundLine.getPartnerCode());
//
//                // Warehouse ID	<-	WH_ID
//                shipmentLine.setWareHouseID(confirmedOutboundLine.getWarehouseId());
//
//                toLines.add(shipmentLine);
//            }
//        }
//
//        Shipment shipment = new Shipment();
//        shipment.setToHeader(toHeader);
//        shipment.setToLines(toLines);
//        log.info("Sending to AX : " + shipment);
//
//        /*
//         * Posting to AX_API
//         */
//        AXAuthToken authToken = authTokenService.generateAXOAuthToken();
//        AXApiResponse apiResponse = warehouseService.postShipmentConfirmation(shipment, authToken.getAccess_token());
//        log.info("apiResponse : " + apiResponse);
//
//        // Capture the AXResponse in Table
//        IntegrationApiResponse response = new IntegrationApiResponse();
//        response.setOrderNumber(toHeader.getTransferOrderNumber());
//        response.setOrderType("OUTBOUND");
//        response.setOrderTypeId(confirmedOutboundHeader.getOutboundOrderTypeId());
//        response.setResponseCode(apiResponse.getStatusCode());
//        response.setResponseText(apiResponse.getMessage());
//        response.setApiUrl(propertiesConfig.getAxapiServiceShipmentUrl());
//        response.setTransDate(new Date());
//        integrationApiResponseRepository.save(response);
//        return apiResponse;
//    }

    /**
     * ReturnPO
     *
     * @param confirmedOutboundHeader
     * @param confirmedOutboundLines
     * @return
     */
//    private AXApiResponse postReturnPO(OutboundHeader confirmedOutboundHeader,
//                                       List<OutboundLine> confirmedOutboundLines) {
//        ReturnPOHeader poHeader = new ReturnPOHeader();
//        poHeader.setPoNumber(confirmedOutboundHeader.getRefDocNumber());    // REF_DOC_NO
//        poHeader.setSupplierInvoice(confirmedOutboundHeader.getRefDocNumber());    // REF_DOC_NO
//
//        List<ReturnPOLine> poLines = new ArrayList<>();
//        for (OutboundLine confirmedOutboundLine : confirmedOutboundLines) {
//
//            log.info("DLV_QTY : " + confirmedOutboundLine.getDeliveryQty());
//            log.info("ReferenceField2 : " + confirmedOutboundLine.getReferenceField2());
//
//            if (confirmedOutboundLine.getDeliveryQty() != null && confirmedOutboundLine.getDeliveryQty() > 0) {
//                ReturnPOLine returnPOLine = new ReturnPOLine();
//
//                // SKU	<-	ITM_CODE
//                returnPOLine.setSku(confirmedOutboundLine.getItemCode());
//
//                // SKU description	<- ITEM_TEXT
//                returnPOLine.setSkuDescription(confirmedOutboundLine.getDescription());
//
//                // Line reference	<-	IB_LINE_NO
//                returnPOLine.setLineReference(confirmedOutboundLine.getLineNumber());
//
//                // Return Qty <-	ORD_QTY
//                returnPOLine.setReturnQty(confirmedOutboundLine.getOrderQty());
//
//                // Shipped Qty	<-	DLV_QTY
//                returnPOLine.setShippedQty(confirmedOutboundLine.getDeliveryQty());
//
//                // Warehouse ID	<-	WH_ID
//                returnPOLine.setWarehouseID(confirmedOutboundLine.getWarehouseId());
//
//                poLines.add(returnPOLine);
//            }
//        }
//
//        ReturnPO returnPO = new ReturnPO();
//        returnPO.setPoHeader(poHeader);
//        returnPO.setPoLines(poLines);
//        log.info("ReturnPO : " + returnPO);
//
//        /*
//         * Posting to AX_API
//         */
//        AXAuthToken authToken = authTokenService.generateAXOAuthToken();
//        AXApiResponse apiResponse = warehouseService.postReturnPOConfirmation(returnPO, authToken.getAccess_token());
//        log.info("apiResponse : " + apiResponse);
//
//        IntegrationApiResponse response = new IntegrationApiResponse();
//        response.setOrderNumber(poHeader.getPoNumber());
//        response.setOrderType("OUTBOUND");
//        response.setOrderTypeId(confirmedOutboundHeader.getOutboundOrderTypeId());
//        response.setResponseCode(apiResponse.getStatusCode());
//        response.setResponseText(apiResponse.getMessage());
//        response.setTransDate(new Date());
//        response.setApiUrl(propertiesConfig.getAxapiServiceReturnPOUrl());
//        integrationApiResponseRepository.save(response);
//
//        return apiResponse;
//    }

    /**
     * @param confirmedOutboundHeader
     * @param confirmedOutboundLines
     * @return
     */
//    private AXApiResponse postSalesOrder(OutboundHeader confirmedOutboundHeader,
//                                         List<OutboundLine> confirmedOutboundLines) {
//        SalesOrderHeader soHeader = new SalesOrderHeader();
//        soHeader.setSalesOrderNumber(confirmedOutboundHeader.getRefDocNumber());    // REF_DOC_NO
//
//        List<SalesOrderLine> soLines = new ArrayList<>();
//        for (OutboundLine confirmedOutboundLine : confirmedOutboundLines) {
//
//            log.info("DLV_QTY : " + confirmedOutboundLine.getDeliveryQty());
//            log.info("ReferenceField2 : " + confirmedOutboundLine.getReferenceField2());
//
//            if (confirmedOutboundLine.getDeliveryQty() != null && confirmedOutboundLine.getDeliveryQty() > 0) {
//                confirmedOutboundLine.setDeliveryConfirmedOn(new Date());
//                SalesOrderLine salesOrderLine = new SalesOrderLine();
//
//                // SKU	<-	ITM_CODE
//                salesOrderLine.setSku(confirmedOutboundLine.getItemCode());
//
//                // SKU description	<- ITEM_TEXT
//                salesOrderLine.setSkuDescription(confirmedOutboundLine.getDescription());
//
//                // Line reference	<-	IB_LINE_NO
//                salesOrderLine.setLineReference(confirmedOutboundLine.getLineNumber());
//
//                // Ordered Qty	<- ORD_QTY
//                salesOrderLine.setOrderedQty(confirmedOutboundLine.getOrderQty());
//
//                // Shipped Qty	<-	DLV_QTY
//                salesOrderLine.setShippedQty(confirmedOutboundLine.getDeliveryQty());
//
//                // Delivery Date <-	DLV_CNF_ON
//                String date = DateUtils.date2String_MMDDYYYY(confirmedOutboundLine.getDeliveryConfirmedOn());
//                salesOrderLine.setDeliveryDate(date);
//
//                // Store ID <-	PARTNER_CODE
//                salesOrderLine.setStoreId(confirmedOutboundLine.getPartnerCode());
//
//                // Warehouse ID	<-	WH_ID
//                salesOrderLine.setWareHouseID(confirmedOutboundLine.getWarehouseId());
//
//                soLines.add(salesOrderLine);
//            }
//        }
//
//        SalesOrder salesOrder = new SalesOrder();
//        salesOrder.setSoHeader(soHeader);
//        salesOrder.setSoLines(soLines);
//        log.info("SalesOrder : " + salesOrder);
//
//        /*
//         * Posting to AX_API
//         */
//        AXAuthToken authToken = authTokenService.generateAXOAuthToken();
//        AXApiResponse apiResponse = warehouseService.postSaleOrderConfirmation(salesOrder, authToken.getAccess_token());
//        log.info("apiResponse : " + apiResponse);
//
//        IntegrationApiResponse response = new IntegrationApiResponse();
//        response.setOrderNumber(soHeader.getSalesOrderNumber());
//        response.setOrderType("OUTBOUND");
//        response.setOrderTypeId(confirmedOutboundHeader.getOutboundOrderTypeId());
//        response.setResponseCode(apiResponse.getStatusCode());
//        response.setResponseText(apiResponse.getMessage());
//        response.setApiUrl(propertiesConfig.getAxapiServiceSalesOrderUrl());
//        response.setTransDate(new Date());
//        integrationApiResponseRepository.save(response);
//
//        return apiResponse;
//    }

    //===================================================================V2==============================================================================

    /**
     * getOutboundLines
     *
     * @return
     */
    public List<OutboundLineV2> getOutboundLinesV2() {
        List<OutboundLineV2> outboundLineList = outboundLineV2Repository.findAll();
        outboundLineList = outboundLineList.stream().filter(n -> n.getDeletionIndicator() == 0).collect(Collectors.toList());
        return outboundLineList;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @return
     */
    public List<OutboundLineV2> getOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                  String preOutboundNo, String refDocNumber, String partnerCode) {
        List<OutboundLineV2> outboundLine =
                outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, 0L);
        if (outboundLine != null) {
            return outboundLine;
        } else {
            throw new BadRequestException("The given OutboundLine ID : "
                    + "companyCodeId : " + companyCodeId
                    + "plantId : " + plantId
                    + "languageId : " + languageId
                    + "warehouseId : " + warehouseId
                    + ", preOutboundNo : " + preOutboundNo
                    + ", refDocNumber : " + refDocNumber
                    + ", partnerCode : " + partnerCode
                    + " doesn't exist.");
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<OutboundLineV2> getOutboundLineV2(List<String> companyCodeId, List<String> plantId, List<String> languageId,
                                                  List<String> warehouseId, List<String> preOutboundNo, List<String> refDocNumber) {
        List<OutboundLineV2> outboundLine =
                outboundLineV2Repository.findByCompanyCodeIdInAndPlantIdInAndLanguageIdInAndWarehouseIdInAndPreOutboundNoInAndRefDocNumberInAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, 0L);
        if (outboundLine != null) {
            return outboundLine;
        } else {
            throw new BadRequestException("The given OutboundLine ID : "
                    + "companyCodeId : " + companyCodeId
                    + "plantId : " + plantId
                    + "languageId : " + languageId
                    + "warehouseId : " + warehouseId
                    + ", preOutboundNo : " + preOutboundNo
                    + ", refDocNumber : " + refDocNumber
                    + " doesn't exist.");
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public Long getOutboundLineCountV2(List<String> companyCodeId, List<String> plantId, List<String> languageId,
                                       List<String> warehouseId, List<String> preOutboundNo, List<String> refDocNumber) {
        Long outboundLineCount =
                outboundLineV2Repository.getOutboundLinesCount(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);
        log.info("OuboundLine count :----------->" + outboundLineCount);
        return outboundLineCount;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param statusIds
     * @return
     */
    public Long getOutboundLineStatusIdCountV2(List<String> companyCodeId, List<String> plantId, List<String> languageId, List<String> warehouseId,
                                               List<String> preOutboundNo, List<String> refDocNumber, List<Long> statusIds) {
        Long outboundLineCount =
                outboundLineV2Repository.getOutboundLinesStatusIdCount(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, statusIds);
        log.info("OuboundLine status Id 47L,51L,57L :----------->" + outboundLineCount);
        return outboundLineCount;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param statusIds
     * @return
     */
    public long getOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                  String preOutboundNo, String refDocNumber, String partnerCode, List<Long> statusIds) {
        long outboundLineCount =
                outboundLineV2Repository.getOutboudLineByWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndStatusIdInAndDeletionIndicatorV2(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIds, 0);
        log.info("OuboundLine status Id 47L,51L,57L :----------->" + outboundLineCount);
        return outboundLineCount;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param statusIds
     * @return
     */
    public List<OutboundLineV2> findOutboundLineByStatusV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                           String preOutboundNo, String refDocNumber, String partnerCode, List<Long> statusIds) {
        List<OutboundLineV2> outboundLine;
        try {
            outboundLine = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndStatusIdInAndDeletionIndicator(
                    companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIds, 0L);
            if (outboundLine == null) {
                throw new BadRequestException("The given OutboundLine ID : "
                        + "companyCodeId : " + companyCodeId
                        + "plantId : " + plantId
                        + "languageId : " + languageId
                        + "warehouseId : " + warehouseId
                        + ", preOutboundNo : " + preOutboundNo
                        + ", refDocNumber : " + refDocNumber
                        + ", partnerCode : " + partnerCode
                        + " doesn't exist.");
            }
            return outboundLine;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;

    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<OutboundLineV2> getOutboundLineV2(String companyCodeId, String plantId, String languageId,
                                                  String warehouseId, String preOutboundNo, String refDocNumber) {
        List<OutboundLineV2> outboundLine =
                outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndReferenceField2AndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, null, 0L);
        if (!outboundLine.isEmpty()) {
            return outboundLine;
        } else {
            return null;
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @return
     */
    public List<OutboundLineV2> getOutboundLineV2(String companyCodeId, String plantId, String languageId,
                                                  String warehouseId, String refDocNumber) {
        List<OutboundLineV2> outboundLine =
                outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, refDocNumber, 0L);
        return outboundLine;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<OutboundLineV2> getOutboundLineForReportsV2(String companyCodeId, String plantId, String languageId,
                                                            String warehouseId, String preOutboundNo, String refDocNumber) {
        List<OutboundLineV2> outboundLine =
                outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndReferenceField2AndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, null, 0L);
        if (outboundLine != null) {
            return outboundLine;
        } else {
            throw new BadRequestException("The given OutboundLine ID : "
                    + "companyCodeId : " + companyCodeId
                    + "plantId : " + plantId
                    + "languageId : " + languageId
                    + "warehouseId : " + warehouseId
                    + ", preOutboundNo : " + preOutboundNo
                    + ", refDocNumber : " + refDocNumber
                    + " doesn't exist.");
        }
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getCountofOrderedLinesV2(String companyCodeId, String plantId, String languageId,
                                               String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> countofOrderedLines = outboundLineV2Repository.getCountofOrderedLinesV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);
        return countofOrderedLines;
    }

    /**
     * getSumOfOrderedQty
     *
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getSumOfOrderedQtyV2(String companyCodeId, String plantId, String languageId,
                                           String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> sumOfOrderedQty = outboundLineV2Repository.getSumOfOrderedQtyV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);
        return sumOfOrderedQty;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param outboundOrderTypeId
     * @return
     */
    public Long getSumOfOrderedQtyByPartnerCodeV2(String companyCodeId, String plantId, String languageId,
                                                  String warehouseId, List<String> preOutboundNo, List<String> refDocNumber, Long outboundOrderTypeId) {
        Long sumOfOrderedQty = outboundLineV2Repository.getSumOfOrderedQtyByPartnerCodeV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, outboundOrderTypeId);
        return sumOfOrderedQty;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getDeliveryLinesV2(String companyCodeId, String plantId, String languageId,
                                         String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> deliveryLines = outboundLineV2Repository.getDeliveryLinesV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);
        return deliveryLines;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @return
     */
    public List<Long> getDeliveryQtyV2(String companyCodeId, String plantId, String languageId,
                                       String warehouseId, String preOutboundNo, String refDocNumber) {
        List<Long> deliveryQtyList = outboundLineV2Repository.getDeliveryQtyV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);
        return deliveryQtyList;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param outboundOrderTypeId
     * @return
     */
    public Long getDeliveryQtyByPartnerCodeV2(String companyCodeId, String plantId, String languageId,
                                              String warehouseId, List<String> preOutboundNo, List<String> refDocNumber, Long outboundOrderTypeId) {
        Long deliveryQty = outboundLineV2Repository.getDeliveryQtyByPartnerCodeV2(companyCodeId, plantId, languageId, warehouseId,
                preOutboundNo, refDocNumber, outboundOrderTypeId);
        return deliveryQty;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNo
     * @return
     */
    public List<Long> getLineItem_NByRefDocNoAndRefField2IsNullV2(String companyCodeId, String plantId, String languageId,
                                                                  String warehouseId, List<String> refDocNo) {
        List<Long> lineItems =
                outboundLineV2Repository.findLineItem_NByRefDocNoAndRefField2IsNull(companyCodeId, plantId, languageId, warehouseId, refDocNo);
        return lineItems;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNo
     * @param startDate
     * @param endDate
     * @return
     */
    public List<Long> getShippedLinesV2(String companyCodeId, String plantId, String languageId,
                                        String warehouseId, List<String> refDocNo, Date startDate, Date endDate) {
        List<Long> lineItems = outboundLineV2Repository.findShippedLines(companyCodeId, plantId, languageId, warehouseId, refDocNo, startDate, endDate);
        return lineItems;
    }

    /**
     * @param preOBNo
     * @param obLineNo
     * @param itemCode
     * @return
     */
    public List<Long> getLineShippedV2(String companyCodeId, String plantId, String languageId, String preOBNo, Long obLineNo, String itemCode) {
        List<Long> lineShippedList = outboundLineV2Repository.findLineShippedV2(companyCodeId, plantId, languageId, preOBNo, obLineNo, itemCode);
        return lineShippedList;
    }

    /**
     * @param refDocNumber
     * @return
     */
    public List<OutBoundLineImpl> getOutBoundLineDataForOutBoundHeaderV2(String companyCodeId, String plantId, String languageId, List<String> refDocNumber) {
        List<OutBoundLineImpl> outBoundLines = outboundLineV2Repository.getOutBoundLineDataForOutBoundHeaderV2(companyCodeId, plantId, languageId, refDocNumber);
        return outBoundLines;
    }

    /**
     * Pass the Selected WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE in OUTBOUNDLINE table and
     * update SATATU_ID as 48
     *
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param lineNumber
     * @param itemCode
     * @return
     * @return
     */
    public OutboundLineV2 getOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                            String preOutboundNo, String refDocNumber, String partnerCode, Long lineNumber, String itemCode) {
        OutboundLineV2 outboundLine = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndLineNumberAndItemCodeAndDeletionIndicator(
                companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode, 0L);
        if (outboundLine != null) {
            return outboundLine;
        }
        throw new BadRequestException("The given OutboundLine ID : " +
                "companyCodeId:" + companyCodeId +
                "plantId:" + plantId +
                "languageId:" + languageId +
                "warehouseId:" + warehouseId +
                ",preOutboundNo:" + preOutboundNo +
                ",refDocNumber:" + refDocNumber +
                ",partnerCode:" + partnerCode +
                ",lineNumber:" + lineNumber +
                ",itemCode:" + itemCode +
                " doesn't exist.");
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param lineNumber
     * @param itemCode
     * @param manufacturerName
     * @return
     */
    public OutboundLineV2 getOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId, String preOutboundNo,
                                            String refDocNumber, String partnerCode, Long lineNumber, String itemCode, String manufacturerName) {
        OutboundLineV2 outboundLine = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndPreOutboundNoAndRefDocNumberAndPartnerCodeAndLineNumberAndItemCodeAndManufacturerNameAndDeletionIndicator(
                companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode, manufacturerName, 0L);
        if (outboundLine != null) {
            return outboundLine;
        }
        throw new BadRequestException("The given OutboundLine ID : " +
                "companyCodeId:" + companyCodeId +
                "plantId:" + plantId +
                "languageId:" + languageId +
                "warehouseId:" + warehouseId +
                ",preOutboundNo:" + preOutboundNo +
                ",refDocNumber:" + refDocNumber +
                ",partnerCode:" + partnerCode +
                ",lineNumber:" + lineNumber +
                ",itemCode:" + itemCode +
                ",manufacturerName:" + manufacturerName +
                " doesn't exist.");
    }

    /**
     * @param searchOutboundLineReport
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<OutboundLineV2> findOutboundLineReportV2(SearchOutboundLineReportV2 searchOutboundLineReport)
            throws ParseException, java.text.ParseException {
        if (searchOutboundLineReport.getStartConfirmedOn() != null && searchOutboundLineReport.getEndConfirmedOn() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLineReport.getStartConfirmedOn(), searchOutboundLineReport.getEndConfirmedOn());
            searchOutboundLineReport.setStartConfirmedOn(dates[0]);
            searchOutboundLineReport.setEndConfirmedOn(dates[1]);
        }

        OutboundLineReportV2Specification spec = new OutboundLineReportV2Specification(searchOutboundLineReport);
        List<OutboundLineV2> results = outboundLineV2Repository.findAll(spec);
        log.info("results: " + results);
        return results;
    }


    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public List<OutboundLineV2> findOutboundLineV2(SearchOutboundLineV2 searchOutboundLine)
            throws ParseException, java.text.ParseException {

        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }

            OutboundLineV2Specification spec = new OutboundLineV2Specification(searchOutboundLine);
            List<OutboundLineV2> outboundLineSearchResults = outboundLineV2Repository.findAll(spec);

            /*
             * Pass WH-ID/REF_DOC_NO/PRE_OB_NO/OB_LINE_NO/ITM_CODE
             * PickConfirmQty & QCQty - from QualityLine table
             */
            if (outboundLineSearchResults != null) {
                for (OutboundLine outboundLineSearchResult : outboundLineSearchResults) {
                    Double qcQty = qualityLineV2Repository.getQualityLineCountV2(
                            outboundLineSearchResult.getCompanyCodeId(), outboundLineSearchResult.getPlantId(),
                            outboundLineSearchResult.getLanguageId(), outboundLineSearchResult.getWarehouseId(),
                            outboundLineSearchResult.getRefDocNumber(), outboundLineSearchResult.getPreOutboundNo(),
                            outboundLineSearchResult.getLineNumber(), outboundLineSearchResult.getItemCode());
//					log.info("qcQty : " + qcQty);
                    if (qcQty != null) {
                        outboundLineSearchResult.setReferenceField10(String.valueOf(qcQty));
                    }

                    Double pickConfirmQty = pickupLineV2Repository.getPickupLineCountV2(
                            outboundLineSearchResult.getCompanyCodeId(), outboundLineSearchResult.getPlantId(),
                            outboundLineSearchResult.getLanguageId(), outboundLineSearchResult.getWarehouseId(),
                            outboundLineSearchResult.getRefDocNumber(), outboundLineSearchResult.getPreOutboundNo(),
                            outboundLineSearchResult.getLineNumber(), outboundLineSearchResult.getItemCode());
//					log.info("pickConfirmQty : " + pickConfirmQty);
                    if (pickConfirmQty != null) {
                        outboundLineSearchResult.setReferenceField9(String.valueOf(pickConfirmQty));
                    }
                }
            }
            return outboundLineSearchResults;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     */
    public Stream<OutboundLineV2> findOutboundLineNewStreamV2(SearchOutboundLineV2 searchOutboundLine)
            throws ParseException {

        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }

            if (searchOutboundLine.getWarehouseId() == null || searchOutboundLine.getWarehouseId().isEmpty()) {
                searchOutboundLine.setWarehouseId(null);
            }
            if (searchOutboundLine.getPreOutboundNo() == null || searchOutboundLine.getPreOutboundNo().isEmpty()) {
                searchOutboundLine.setPreOutboundNo(null);
            }
            if (searchOutboundLine.getRefDocNumber() == null || searchOutboundLine.getRefDocNumber().isEmpty()) {
                searchOutboundLine.setRefDocNumber(null);
            }
            if (searchOutboundLine.getLineNumber() == null || searchOutboundLine.getLineNumber().isEmpty()) {
                searchOutboundLine.setLineNumber(null);
            }
            if (searchOutboundLine.getItemCode() == null || searchOutboundLine.getItemCode().isEmpty()) {
                searchOutboundLine.setItemCode(null);
            }
            if (searchOutboundLine.getStatusId() == null || searchOutboundLine.getStatusId().isEmpty()) {
                searchOutboundLine.setStatusId(null);
            }
            if (searchOutboundLine.getOrderType() == null || searchOutboundLine.getOrderType().isEmpty()) {
                searchOutboundLine.setOrderType(null);
            }
            if (searchOutboundLine.getPartnerCode() == null || searchOutboundLine.getPartnerCode().isEmpty()) {
                searchOutboundLine.setPartnerCode(null);
            }
            log.info("Find OutboundLine Stream Search Input: " + searchOutboundLine);
            OutboundLineV2Specification spec = new OutboundLineV2Specification(searchOutboundLine);
            Stream<OutboundLineV2> outboundLineSearchResults = outboundLineV2Repository.stream(spec, OutboundLineV2.class);

            return outboundLineSearchResults;

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     */
    public List<OutboundLineOutput> findOutboundLineNewV2(SearchOutboundLineV2 searchOutboundLine) throws ParseException {

        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }

            if (searchOutboundLine.getWarehouseId() == null || searchOutboundLine.getWarehouseId().isEmpty()) {
                searchOutboundLine.setWarehouseId(null);
            }
            if (searchOutboundLine.getPreOutboundNo() == null || searchOutboundLine.getPreOutboundNo().isEmpty()) {
                searchOutboundLine.setPreOutboundNo(null);
            }
            if (searchOutboundLine.getRefDocNumber() == null || searchOutboundLine.getRefDocNumber().isEmpty()) {
                searchOutboundLine.setRefDocNumber(null);
            }
            if (searchOutboundLine.getLineNumber() == null || searchOutboundLine.getLineNumber().isEmpty()) {
                searchOutboundLine.setLineNumber(null);
            }
            if (searchOutboundLine.getItemCode() == null || searchOutboundLine.getItemCode().isEmpty()) {
                searchOutboundLine.setItemCode(null);
            }
            if (searchOutboundLine.getStatusId() == null || searchOutboundLine.getStatusId().isEmpty()) {
                searchOutboundLine.setStatusId(null);
            }
            if (searchOutboundLine.getOrderType() == null || searchOutboundLine.getOrderType().isEmpty()) {
                searchOutboundLine.setOrderType(null);
            }
            if (searchOutboundLine.getPartnerCode() == null || searchOutboundLine.getPartnerCode().isEmpty()) {
                searchOutboundLine.setPartnerCode(null);
            }
            if (searchOutboundLine.getSalesOrderNumber() == null || searchOutboundLine.getSalesOrderNumber().isEmpty()) {
                searchOutboundLine.setSalesOrderNumber(null);
            }
            if (searchOutboundLine.getTargetBranchCode() == null || searchOutboundLine.getTargetBranchCode().isEmpty()) {
                searchOutboundLine.setTargetBranchCode(null);
            }
            if (searchOutboundLine.getManufacturerName() == null || searchOutboundLine.getManufacturerName().isEmpty()) {
                searchOutboundLine.setManufacturerName(null);
            }


            if (searchOutboundLine.getMaterialNo() != null && searchOutboundLine.getMaterialNo().isEmpty()) {
                searchOutboundLine.setMaterialNo(null);
            }
            if (searchOutboundLine.getPriceSegment() != null && searchOutboundLine.getPriceSegment().isEmpty()) {
                searchOutboundLine.setPriceSegment(null);
            }
            if (searchOutboundLine.getArticleNo() != null && searchOutboundLine.getArticleNo().isEmpty()) {
                searchOutboundLine.setArticleNo(null);
            }
            if (searchOutboundLine.getGender() != null && searchOutboundLine.getGender().isEmpty()) {
                searchOutboundLine.setGender(null);
            }
            if (searchOutboundLine.getColor() != null && searchOutboundLine.getColor().isEmpty()) {
                searchOutboundLine.setColor(null);
            }
            if (searchOutboundLine.getSize() != null && searchOutboundLine.getSize().isEmpty()) {
                searchOutboundLine.setSize(null);
            }
            if (searchOutboundLine.getNoPairs() != null && searchOutboundLine.getNoPairs().isEmpty()) {
                searchOutboundLine.setNoPairs(null);
            }
            if (searchOutboundLine.getBarcodeId() != null && searchOutboundLine.getBarcodeId().isEmpty()) {
                searchOutboundLine.setBarcodeId(null);
            }


            log.info("Find OutboundLine Search Input: " + searchOutboundLine);
            List<OutboundLineOutput> outboundLineSearchResults = outboundLineV2Repository.findOutboundLine(
                    searchOutboundLine.getCompanyCodeId(), searchOutboundLine.getLanguageId(),
                    searchOutboundLine.getPlantId(), searchOutboundLine.getWarehouseId(),
                    searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate(), searchOutboundLine.getPreOutboundNo(),
                    searchOutboundLine.getRefDocNumber(), searchOutboundLine.getLineNumber(), searchOutboundLine.getItemCode(),
                    searchOutboundLine.getSalesOrderNumber(), searchOutboundLine.getTargetBranchCode(), searchOutboundLine.getManufacturerName(),
                    searchOutboundLine.getStatusId(), searchOutboundLine.getOrderType(),
                    searchOutboundLine.getMaterialNo(), searchOutboundLine.getPriceSegment(),
                    searchOutboundLine.getArticleNo(), searchOutboundLine.getGender(),
                    searchOutboundLine.getColor(), searchOutboundLine.getSize(),
                    searchOutboundLine.getNoPairs(),
                    searchOutboundLine.getPartnerCode());
            log.info("OutboundLine search results : " + outboundLineSearchResults.size());
            return outboundLineSearchResults;

        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * createOutboundLine
     *
     * @param newOutboundLine
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public OutboundLineV2 createOutboundLineV2(OutboundLineV2 newOutboundLine, String loginUserID) throws java.text.ParseException {
        OutboundLineV2 dbOutboundLine = new OutboundLineV2();
        log.info("newOutboundLine : " + newOutboundLine);
        BeanUtils.copyProperties(newOutboundLine, dbOutboundLine, CommonUtils.getNullPropertyNames(newOutboundLine));

        IKeyValuePair description = stagingLineV2Repository.getDescription(dbOutboundLine.getCompanyCodeId(),
                dbOutboundLine.getLanguageId(),
                dbOutboundLine.getPlantId(),
                dbOutboundLine.getWarehouseId());

        if (dbOutboundLine.getStatusId() != null) {
            statusDescription = stagingLineV2Repository.getStatusDescription(dbOutboundLine.getStatusId(), dbOutboundLine.getLanguageId());
            dbOutboundLine.setStatusDescription(statusDescription);
        }

        dbOutboundLine.setCompanyDescription(description.getCompanyDesc());
        dbOutboundLine.setPlantDescription(description.getPlantDesc());
        dbOutboundLine.setWarehouseDescription(description.getWarehouseDesc());

        dbOutboundLine.setDeletionIndicator(0L);
        dbOutboundLine.setCreatedBy(loginUserID);
        dbOutboundLine.setUpdatedBy(loginUserID);
        dbOutboundLine.setCreatedOn(new Date());
        dbOutboundLine.setUpdatedOn(new Date());
        return outboundLineV2Repository.save(dbOutboundLine);
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param lineNumber
     * @param itemCode
     * @param loginUserID
     * @param updateOutboundLine
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    @Retryable(value = {SQLException.class, SQLServerException.class, CannotAcquireLockException.class,
            LockAcquisitionException.class, UnexpectedRollbackException.class}, maxAttempts = 2, backoff = @Backoff(delay = 2000))
    public OutboundLineV2 updateOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId, String preOutboundNo, String refDocNumber,
                                               String partnerCode, Long lineNumber, String itemCode, String loginUserID, OutboundLineV2 updateOutboundLine)
            throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
        OutboundLineV2 outboundLine = getOutboundLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode, updateOutboundLine.getManufacturerName());
        BeanUtils.copyProperties(updateOutboundLine, outboundLine, CommonUtils.getNullPropertyNames(updateOutboundLine));
        outboundLine.setUpdatedBy(loginUserID);
        outboundLine.setUpdatedOn(new Date());

        if (updateOutboundLine != null && updateOutboundLine.getStatus() != null) {
            statusDescription = stagingLineV2Repository.getStatusDescription(updateOutboundLine.getStatusId(), languageId);
            outboundLine.setStatusDescription(statusDescription);
        }

        List<OutboundLineV2> outboundLineList = getOutboundLineV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber);
        List<OutboundLineV2> outboundLineListStatus90 = null;
        if (outboundLineList != null && !outboundLineList.isEmpty()) {
            log.info("outboundLineList : " + outboundLineList);
            Long outboundLineCount = outboundLineList.stream().count();
            log.info("outboundLine count : " + outboundLineCount);
            outboundLineListStatus90 = outboundLineList.stream().filter(a -> a.getStatusId() == 90L).collect(Collectors.toList());
            Long outboundLineCountStatus90 = outboundLineListStatus90.stream().count();
            log.info("outboundLineListCount : " + outboundLineCountStatus90);
            if (outboundLineCount.equals(outboundLineCountStatus90)) {
                OutboundHeaderV2 outboundHeader = outboundHeaderService.getOutboundHeaderV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber);
                if (outboundHeader != null) {
                    outboundHeader.setStatusId(90L);
                    statusDescription = stagingLineV2Repository.getStatusDescription(90L, languageId);
                    outboundHeader.setStatusDescription(statusDescription);
                    outboundHeaderV2Repository.save(outboundHeader);
                    log.info("Outbound Header Updated to Status 90: " + outboundHeader);
                }
            }
        }

        outboundLineV2Repository.save(outboundLine);
        return outboundLine;
    }

    /**
     * @param loginUserID
     * @param updateOutboundLines
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public List<OutboundLineV2> updateOutboundLinesV2(String loginUserID, List<OutboundLineOutput> updateOutboundLines)
            throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
        List<OutboundLineV2> updatedOutboundLines = new ArrayList<>();
        List<Long> lineNumbers = new ArrayList<>();
        List<String> itemCodes = new ArrayList<>();
        String warehouseId = null;
        String preOutboundNo = null;
        String refDocNumber = null;
        String partnerCode = null;
        for (OutboundLineOutput updateOutboundLine : updateOutboundLines) {
            OutboundLineV2 outboundLine = getOutboundLineV2(
                    updateOutboundLine.getCompanyCodeId(),
                    updateOutboundLine.getPlantId(),
                    updateOutboundLine.getLanguageId(),
                    updateOutboundLine.getWarehouseId(),
                    updateOutboundLine.getPreOutboundNo(),
                    updateOutboundLine.getRefDocNumber(), updateOutboundLine.getPartnerCode(), updateOutboundLine.getLineNumber(),
                    updateOutboundLine.getItemCode());
            BeanUtils.copyProperties(updateOutboundLine, outboundLine, CommonUtils.getNullPropertyNames(updateOutboundLine));
            outboundLine.setUpdatedBy(loginUserID);
            outboundLine.setUpdatedOn(new Date());
            statusDescription = stagingLineV2Repository.getStatusDescription(outboundLine.getStatusId(), outboundLine.getLanguageId());
            outboundLine.setStatusDescription(statusDescription);
            outboundLine = outboundLineRepository.save(outboundLine);
            updatedOutboundLines.add(outboundLine);

            warehouseId = updateOutboundLine.getWarehouseId();
            preOutboundNo = updateOutboundLine.getPreOutboundNo();
            refDocNumber = updateOutboundLine.getRefDocNumber();
            partnerCode = updateOutboundLine.getPartnerCode();
            lineNumbers.add(updateOutboundLine.getLineNumber());
            itemCodes.add(updateOutboundLine.getItemCode());
        }
        log.info("-----outboundLines-updated----> : " + updatedOutboundLines);
        return updatedOutboundLines;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param loginUserID
     * @param updateOutboundLine
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public List<OutboundLineV2> updateOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                     String preOutboundNo, String refDocNumber, String partnerCode,
                                                     String loginUserID, OutboundLineV2 updateOutboundLine)
            throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
        List<OutboundLineV2> outboundLines = getOutboundLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode);
        for (OutboundLine outboundLine : outboundLines) {
            BeanUtils.copyProperties(updateOutboundLine, outboundLine, CommonUtils.getNullPropertyNames(updateOutboundLine));
            outboundLine.setUpdatedBy(loginUserID);
            outboundLine.setUpdatedOn(new Date());
            outboundLineRepository.save(outboundLine);
        }
        return outboundLines;
    }

    /**
     * deleteOutboundLine
     *
     * @param loginUserID
     * @param lineNumber
     */
    public void deleteOutboundLineV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                     String preOutboundNo, String refDocNumber, String partnerCode, Long lineNumber,
                                     String itemCode, String loginUserID) throws java.text.ParseException {
        OutboundLineV2 outboundLine = getOutboundLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumber, itemCode);
        if (outboundLine != null) {
            outboundLine.setDeletionIndicator(1L);
            outboundLine.setUpdatedBy(loginUserID);
            outboundLine.setUpdatedOn(new Date());
            outboundLineV2Repository.save(outboundLine);
        } else {
            throw new EntityNotFoundException("Error in deleting Id: " + lineNumber);
        }
    }

    /**
     * @param outboundIntegrationHeader
     * @param preOutboundNo
     * @param refDocNumber
     * @param warehouseId
     * @return
     */
    public List<OutboundLineV2> updateOutboundLineForSalesInvoice(OutboundIntegrationHeaderV2 outboundIntegrationHeader,
                                                                  String preOutboundNo, String refDocNumber, String warehouseId) throws java.text.ParseException {

        List<OutboundLineV2> dbOutboundLineList = getOutboundLineV2(outboundIntegrationHeader.getCompanyCode(),
                outboundIntegrationHeader.getBranchCode(), "EN", warehouseId, preOutboundNo, refDocNumber);
        if (dbOutboundLineList != null) {
            List<OutboundLineV2> updateOutboundLineList = new ArrayList<>();
            for (OutboundLineV2 dbOutboundLine : dbOutboundLineList) {
                dbOutboundLine.setSalesInvoiceNumber(outboundIntegrationHeader.getSalesInvoiceNumber());
                dbOutboundLine.setSalesOrderNumber(outboundIntegrationHeader.getSalesOrderNumber());
                dbOutboundLine.setInvoiceDate(outboundIntegrationHeader.getRequiredDeliveryDate());
                dbOutboundLine.setDeliveryType(outboundIntegrationHeader.getDeliveryType());
                dbOutboundLine.setCustomerId(outboundIntegrationHeader.getCustomerId());
                dbOutboundLine.setCustomerName(outboundIntegrationHeader.getCustomerName());
                dbOutboundLine.setAddress(outboundIntegrationHeader.getAddress());
                dbOutboundLine.setPhoneNumber(outboundIntegrationHeader.getPhoneNumber());
                dbOutboundLine.setAlternateNo(outboundIntegrationHeader.getAlternateNo());
                dbOutboundLine.setStatus(outboundIntegrationHeader.getStatus());
                dbOutboundLine.setUpdatedOn(new Date());
                updateOutboundLineList.add(dbOutboundLine);
            }
            outboundLineV2Repository.saveAll(updateOutboundLineList);
        }

        return dbOutboundLineList;
    }

    /**
     * @param outboundReversalInputList
     * @param loginUserID
     * @return
     * @throws ParseException
     * @throws java.text.ParseException
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    public List<OutboundReversalV2> batchOutboundReversal(List<InboundReversalInput> outboundReversalInputList, String loginUserID) throws ParseException, java.text.ParseException, InvocationTargetException, IllegalAccessException {
        log.info("OutboundReversal Input: " + outboundReversalInputList);
        if (outboundReversalInputList != null && !outboundReversalInputList.isEmpty()) {
            for (InboundReversalInput outboundReversalInput : outboundReversalInputList) {
                doReversalBatchV2(
                        outboundReversalInput.getCompanyCodeId(),
                        outboundReversalInput.getPlantId(),
                        outboundReversalInput.getLanguageId(),
                        outboundReversalInput.getWarehouseId(),
                        outboundReversalInput.getRefDocNumber(),
                        outboundReversalInput.getItemCode(),
                        outboundReversalInput.getManufacturerName(),
                        loginUserID);
            }
        }
        return null;
    }

    @Transactional(rollbackFor = {Exception.class, Throwable.class})
    public List<OutboundReversalV2> doReversalBatchV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                      String refDocNumber, String itemCode, String manufacturerName, String loginUserID)
            throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
        List<OutboundLineV2> outboundLineList =
                outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndItemCodeAndManufacturerNameAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, refDocNumber, itemCode, manufacturerName, 0L);
        log.info("outboundLineList---------> : " + outboundLineList);

        List<OutboundReversalV2> outboundReversalList = new ArrayList<>();
        for (OutboundLineV2 outboundLine : outboundLineList) {
            Warehouse warehouse = getWarehouse(warehouseId, companyCodeId, plantId, languageId);
            /*--------------STEP 1-------------------------------------*/
            // If STATUS_ID = 57 - Reversal of QC/Picking confirmation
            if (outboundLine.getStatusId() == 57L) {
                //Get current status id for inventory update
                Long outboundLineStatusIdBeforeUpdate = outboundLine.getStatusId();

                outboundLine.setDeliveryQty(0D);
                outboundLine.setReversedBy(loginUserID);
                outboundLine.setReversedOn(new Date());
                outboundLine.setStatusId(47L);
                statusDescription = stagingLineV2Repository.getStatusDescription(47L, outboundLine.getLanguageId());
                outboundLine.setStatusDescription(statusDescription);
                outboundLine = outboundLineV2Repository.save(outboundLine);
                log.info("outboundLine updated : " + outboundLine);

                /*--------------STEP 2-------------------------------------
                 * Pass WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values fetched
                 * from OUTBOUNDHEADER and OUTBOUNDLINE table into QCLINE table  and update STATUS_ID = 56
                 */
                List<QualityLineV2> qualityLine = qualityLineService.deleteQualityLineForReversalV2(outboundLine.getCompanyCodeId(),
                        outboundLine.getPlantId(), outboundLine.getLanguageId(), outboundLine.getWarehouseId(),
                        outboundLine.getPreOutboundNo(), outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                        outboundLine.getLineNumber(), outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                log.info("QualityLine----------Deleted-------> : " + qualityLine);

                List<OutboundLineInterim> outboundLineInterim = qualityLineService.deleteOutboundLineInterimForReversalV2(
                        outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                        outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                log.info("OutboundLineInterim----------Deleted-------> : " + outboundLineInterim);

                if (qualityLine != null && qualityLine.size() > 0) {
                    for (QualityLine qualityLineData : qualityLine) {
                        List<QualityHeaderV2> qualityHeader = qualityHeaderService.deleteQualityHeaderForReversalV2(outboundLine.getCompanyCodeId(),
                                outboundLine.getPlantId(), outboundLine.getLanguageId(), outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), refDocNumber,
                                qualityLineData.getQualityInspectionNo(), qualityLineData.getActualHeNo(), loginUserID);
                        log.info("QualityHeader----------Deleted-------> : " + qualityHeader);
                    }
                }

                /*---------------STEP 3------------------------------------
                 * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from QCLINE table and
                 * pass the keys in PICKUPLINE table  and update STATUS_ID = 53
                 */
                // HAREESH 06/09/2022 change from single line delete to multiple line delete since there maybe be multiple records for same parameter
                List<PickupLineV2> pickupLineList = pickupLineService.deletePickupLineForReversalV2(outboundLine.getCompanyCodeId(),
                        outboundLine.getPlantId(), outboundLine.getLanguageId(), outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                log.info("PickupLine----------Deleted-------> : ");

                /*---------------STEP 3.1-----Inventory update-------------------------------
                 * Pass WH_ID/_ITM_CODE/ST_BIN of BIN_CLASS_ID=5/PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE
                 * in INVENTORY table and update INV_QTY as (INV_QTY - DLV_QTY ) and
                 * delete the record if INV_QTY = 0 (Update 1)
                 */
                if (pickupLineList != null && !pickupLineList.isEmpty()) {
                    for (PickupLineV2 pickupLine : pickupLineList) {
//                        InventoryV2 inventory = updateInventory1V2(pickupLine, outboundLineStatusIdBeforeUpdate);

                        //Get pickupheader for inventory update
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.getPickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(),
                                outboundLine.getLanguageId(), outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode());
                        log.info("get pickupHeader : " + pickupHeader);

                        /*---------------STEP 5-----OrderManagement update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPHEADER table
                         * and pass the keys in ORDERMANAGEMENTLINE table and update STATUS_ID as 47
                         */
                        // HAREESH 07/09/2022 change from single line get to multiple line get since there maybe be multiple records for same parameter
                        if (pickupHeader != null) {
                            for (PickupHeaderV2 pickupHeaderData : pickupHeader) {
                                List<OrderManagementLineV2> orderManagementLine = updateOrderManagementLineForReversalV2(pickupHeaderData, loginUserID);
                                log.info("orderManagementLine updated : " + orderManagementLine);
                            }

                        }

                        /*---------------STEP 3.2-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN from PICK_ST_BIN /PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE
                         * in INVENTORY table and update INV_QTY as (INV_QTY + DLV_QTY ) - (Update 2)
                         */
//                        if (inventory != null) {
                        InventoryV2 inventory = inventoryService.getInventoryV2(
                                pickupLine.getCompanyCodeId(), pickupLine.getPlantId(), pickupLine.getLanguageId(),
                                pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(),
                                pickupLine.getItemCode(), pickupLine.getPickedStorageBin(), pickupLine.getManufacturerName());

                        // HAREESH -28-08-2022 change to update allocated qty
                        if (inventory != null && pickupHeader != null) {
//								for (PickupHeader pickupHeaderData : pickupHeader) {
//									Double ALLOC_QTY = (inventory.getAllocatedQuantity() != null ? inventory.getAllocatedQuantity() : 0) + (pickupHeaderData.getPickToQty() != null ? pickupHeaderData.getPickToQty() : 0);
//									inventory.setAllocatedQuantity(ALLOC_QTY);
//                            Double INV_QTY = inventory.getInventoryQuantity() + pickupLine.getPickConfirmQty();
                            Double INV_QTY = (inventory.getInventoryQuantity() != null ? inventory.getInventoryQuantity() : 0) + (pickupLine.getPickConfirmQty() != null ? pickupLine.getPickConfirmQty() : 0);
                            inventory.setInventoryQuantity(INV_QTY);
                            Double ALLOC_QTY = 0D;
                            if (inventory.getAllocatedQuantity() != null) {
                                ALLOC_QTY = inventory.getAllocatedQuantity();
                            }
                            inventory.setReferenceField4(INV_QTY + ALLOC_QTY);
//                                inventory = inventoryV2Repository.save(inventory);
//                                log.info("inventory updated : " + inventory);
                            InventoryV2 newInventoryV2 = new InventoryV2();
                            BeanUtils.copyProperties(inventory, newInventoryV2, CommonUtils.getNullPropertyNames(inventory));
                            newInventoryV2.setUpdatedOn(new Date());
//                            newInventoryV2.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 3));
                            InventoryV2 createdInventoryV2 = inventoryV2Repository.save(newInventoryV2);
                            log.info("InventoryV2 created : " + createdInventoryV2);
//								}
                        }
//                        }


                        /*------------------------Record insertion in Outbound Reversal table----------------------------*/
                        /////////RECORD-1/////////////////////////////////////////////////////////////////////////////////
                        for (QualityLineV2 qualityLineData : qualityLine) {
                            String reversalType = "QUALITY";
                            Double reversedQty = qualityLineData.getQualityQty();
                            OutboundReversalV2 createdOutboundReversal = createOutboundReversalV2(warehouse, reversalType, refDocNumber,
                                    qualityLineData.getManufacturerName(), outboundLine.getPartnerCode(), outboundLine.getTargetBranchCode(), itemCode,
                                    qualityLineData.getPickPackBarCode(), reversedQty, 60L, loginUserID,
                                    outboundLine.getSalesOrderNumber(), qualityLineData.getBarcodeId());
                            outboundReversalList.add(createdOutboundReversal);

                            /////////RECORD-2/////////////////////////////////////////////////////////////////////////////////
                            reversalType = "PICKING";
                            reversedQty = pickupLine.getPickConfirmQty();
                            createdOutboundReversal = createOutboundReversalV2(warehouse, reversalType, refDocNumber, outboundLine.getManufacturerName(),
                                    outboundLine.getPartnerCode(), outboundLine.getTargetBranchCode(), itemCode, qualityLineData.getPickPackBarCode(), reversedQty,
                                    outboundLine.getStatusId(), loginUserID, outboundLine.getSalesOrderNumber(), qualityLineData.getBarcodeId());
                            outboundReversalList.add(createdOutboundReversal);
                        }

                        /*-----------------------InventoryMovement----------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 1-----------------------
//                        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
//                        Long BIN_CLASS_ID = 5L;
//                        StorageBinV2 storageBin = mastersService.getStorageBin(
//                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
//                                outboundLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
//                        String movementDocumentNo = outboundLine.getDeliveryOrderNo();
//                        String stBin = storageBin.getStorageBin();
//                        String movementQtyValue = "N";
//                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
//                                movementQtyValue, loginUserID, false);
//                        log.info("InventoryMovement created for update 1-->: " + inventoryMovement);

                        /*----------------------UPDATE-2------------------------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 2-----------------------
                        String movementDocumentNo = pickupLine.getPickupNumber();
                        String stBin = pickupLine.getPickedStorageBin();
                        String movementQtyValue = "P";
                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 2-->: " + inventoryMovement);
                    }


                    //Delete pickupheader after inventory update
                    for (PickupLineV2 pickupLine : pickupLineList) {
                        /*---------------STEP 4-----PickupHeader update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPLINE table
                         * and pass the keys in PICKUPHEADER table and Delete PickUpHeader
                         */
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.deletePickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode(), loginUserID);
                        log.info("pickupHeader deleted : " + pickupHeader);
                    }
                }
            }

            /*-----------------------------Next Process----------------------------------------------------------*/
            // If STATUS_ID = 50 - Reversal of Picking Confirmation
            // HAREESH 27-08-2022 added status id 51
            if (outboundLine.getStatusId() == 50L || outboundLine.getStatusId() == 51L) {
                /*----------------------STEP 1------------------------------------------------
                 * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from OUTBOUNDLINE table and
                 * pass the keys in PICKUPLINE table and update STATUS_ID=53 and Delete the record
                 */
                // HAREESH 25/11/2022 update outboundline
                //Get current status id for inventory update
                Long outboundLineStatusIdBeforeUpdate = outboundLine.getStatusId();
                outboundLine.setStatusId(47L);
                outboundLine = outboundLineV2Repository.save(outboundLine);
                log.info("outboundLine updated : " + outboundLine);

                // HAREESH 07/09/2022 change from single line delete to multiple line delete since there maybe be multiple records for same parameter
                List<PickupLineV2> pickupLineList = pickupLineService.deletePickupLineForReversalV2(
                        outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                        outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                if (pickupLineList != null && !pickupLineList.isEmpty()) {
                    for (PickupLineV2 pickupLine : pickupLineList) {
                        //get pickup header
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.getPickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode());
                        log.info("get pickupHeader : " + pickupHeader);

                        List<QualityLineV2> qualityLine = qualityLineService.deleteQualityLineForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                                outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                        log.info("QualityLine----------Deleted-------> : " + qualityLine);

                        // DELETE QUALITY_HEADER
                        List<QualityHeaderV2> dbQualityHeader = qualityHeaderService.getInitialQualityHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), outboundLine.getRefDocNumber(),
                                pickupLine.getPickupNumber(), outboundLine.getPartnerCode());
                        if (dbQualityHeader != null && dbQualityHeader.size() > 0) {
                            for (QualityHeaderV2 qualityHeaderData : dbQualityHeader) {
                                QualityHeaderV2 qualityHeader = qualityHeaderService.deleteQualityHeaderV2(
                                        outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                        outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), refDocNumber,
                                        qualityHeaderData.getQualityInspectionNo(), qualityHeaderData.getActualHeNo(), loginUserID);
                                log.info("QualityHeader----------Deleted-------> : " + qualityHeader);
                            }
                        }

                        /*---------------STEP 3-----OrderManagementLine update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPHEADER table and
                         * pass the keys in ORDERMANAGEMENTLINE table  and update STATUS_ID as 47
                         */
                        // HAREESH 07/09/2022 change from single line get to multiple line get since there maybe be multiple records for same parameter
                        if (pickupHeader != null) {
                            for (PickupHeaderV2 pickupHeaderData : pickupHeader) {
                                List<OrderManagementLineV2> orderManagementLine = updateOrderManagementLineForReversalV2(pickupHeaderData, loginUserID);
                                log.info("orderManagementLine updated : " + orderManagementLine);
                            }
                        }

                        /*---------------STEP 3.1-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN of BIN_CLASS_ID=4/PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE in
                         * INVENTORY table and update INV_QTY as (INV_QTY - PICK_CNF_QTY ) and
                         * delete the record If INV_QTY = 0 - (Update 1)
                         */
//                        updateInventory1V2(pickupLine, outboundLineStatusIdBeforeUpdate);

                        /*---------------STEP 3.2-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN from PICK_ST_BIN/PACK_BARCODE from PICK_PACK_BARCODE of PICKUPLINE in
                         * INVENTORY table and update INV_QTY as (INV_QTY + PICK_CNF_QTY )- (Update 2)
                         */
                        InventoryV2 inventory = inventoryService.getInventoryV2(pickupLine.getCompanyCodeId(), pickupLine.getPlantId(), pickupLine.getLanguageId(),
                                pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(), pickupLine.getItemCode(), pickupLine.getPickedStorageBin(), pickupLine.getManufacturerName());

                        if (inventory != null) {
                            // HAREESH -28-08-2022 change to update allocated qty
                            Double INV_QTY = (inventory.getInventoryQuantity() != null ? inventory.getInventoryQuantity() : 0) + (pickupLine.getPickConfirmQty() != null ? pickupLine.getPickConfirmQty() : 0);
                            if (INV_QTY < 0) {
                                log.info("inventory qty calculated is less than 0: " + INV_QTY);
                                INV_QTY = Double.valueOf(0);
                            }
                            inventory.setInventoryQuantity(INV_QTY);
                            Double ALLOC_QTY = 0D;
                            if (inventory.getAllocatedQuantity() != null) {
                                ALLOC_QTY = inventory.getAllocatedQuantity();
                            }
                            inventory.setReferenceField4(INV_QTY + ALLOC_QTY);
//                            inventory = inventoryV2Repository.save(inventory);
//                            log.info("inventory updated : " + inventory);
                            InventoryV2 newInventoryV2 = new InventoryV2();
                            BeanUtils.copyProperties(inventory, newInventoryV2, CommonUtils.getNullPropertyNames(inventory));
                            newInventoryV2.setUpdatedOn(new Date());
                            newInventoryV2.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 3));
                            InventoryV2 createdInventoryV2 = inventoryV2Repository.save(newInventoryV2);
                            log.info("InventoryV2 created : " + createdInventoryV2);
                        }

                        /*------------------------Record insertion in Outbound Reversal table----------------------------*/
                        /////////RECORD-1/////////////////////////////////////////////////////////////////////////////////
                        String reversalType = "PICKING";
                        Double reversedQty = pickupLine.getPickConfirmQty();
                        OutboundReversalV2 createdOutboundReversal = createOutboundReversalV2(warehouse, reversalType, refDocNumber,
                                outboundLine.getManufacturerName(), outboundLine.getPartnerCode(), outboundLine.getTargetBranchCode(), itemCode,
                                pickupLine.getPickedPackCode(), reversedQty, outboundLine.getStatusId(), loginUserID,
                                outboundLine.getSalesOrderNumber(), pickupLine.getBarcodeId());
                        outboundReversalList.add(createdOutboundReversal);
                        /****************************************************************************/

                        /*-----------------------InventoryMovement----------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 1-----------------------
//                        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
//                        Long BIN_CLASS_ID = 4L;
//                        StorageBinV2 storageBin = mastersService.getStorageBin(outboundLine.getCompanyCodeId(), outboundLine.getPlantId(),
//                                outboundLine.getLanguageId(), outboundLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
//
//                        String movementDocumentNo = pickupLine.getRefDocNumber();
//                        String stBin = storageBin.getStorageBin();
//                        String movementQtyValue = "N";
//                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
//                                movementQtyValue, loginUserID, false);
//                        log.info("InventoryMovement created for update 1-->: " + inventoryMovement);

                        /*----------------------UPDATE-2------------------------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 2-----------------------
                        String movementDocumentNo = pickupLine.getPickupNumber();
                        String stBin = pickupLine.getPickedStorageBin();
                        String movementQtyValue = "P";
                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 2-->: " + inventoryMovement);
                    }

                    //Delete pickupheader after inventory update
                    for (PickupLineV2 pickupLine : pickupLineList) {
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.deletePickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode(), loginUserID);
                        log.info("pickupHeader deleted : " + pickupHeader);
                    }
                }
            }
        }

        return outboundReversalList;
    }

    /**
     * @param refDocNumber
     * @param itemCode
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    @Transactional(rollbackFor = {Exception.class, Throwable.class})
    public List<OutboundReversalV2> doReversalV2(String refDocNumber, String itemCode, String manufacturerName, String loginUserID)
            throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
        List<OutboundLineV2> outboundLineList =
                outboundLineV2Repository.findByRefDocNumberAndItemCodeAndManufacturerNameAndDeletionIndicator(refDocNumber, itemCode, manufacturerName, 0L);
        log.info("outboundLineList---------> : " + outboundLineList);

        List<OutboundReversalV2> outboundReversalList = new ArrayList<>();
        for (OutboundLineV2 outboundLine : outboundLineList) {
            Warehouse warehouse = getWarehouse(outboundLine.getWarehouseId(), outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId());
            /*--------------STEP 1-------------------------------------*/
            // If STATUS_ID = 57 - Reversal of QC/Picking confirmation
            if (outboundLine.getStatusId() == 57L) {
                //Get current status id for inventory update
                Long outboundLineStatusIdBeforeUpdate = outboundLine.getStatusId();

                outboundLine.setDeliveryQty(0D);
                outboundLine.setReversedBy(loginUserID);
                outboundLine.setReversedOn(new Date());
                outboundLine.setStatusId(47L);
                statusDescription = stagingLineV2Repository.getStatusDescription(47L, outboundLine.getLanguageId());
                outboundLine.setStatusDescription(statusDescription);
                outboundLine = outboundLineV2Repository.save(outboundLine);
                log.info("outboundLine updated : " + outboundLine);

                /*--------------STEP 2-------------------------------------
                 * Pass WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values fetched
                 * from OUTBOUNDHEADER and OUTBOUNDLINE table into QCLINE table  and update STATUS_ID = 56
                 */
                List<QualityLineV2> qualityLine = qualityLineService.deleteQualityLineForReversalV2(outboundLine.getCompanyCodeId(),
                        outboundLine.getPlantId(), outboundLine.getLanguageId(), outboundLine.getWarehouseId(),
                        outboundLine.getPreOutboundNo(), outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                        outboundLine.getLineNumber(), outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                log.info("QualityLine----------Deleted-------> : " + qualityLine);

                List<OutboundLineInterim> outboundLineInterim = qualityLineService.deleteOutboundLineInterimForReversalV2(
                        outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                        outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                log.info("OutboundLineInterim----------Deleted-------> : " + outboundLineInterim);

                if (qualityLine != null && qualityLine.size() > 0) {
                    for (QualityLine qualityLineData : qualityLine) {
                        List<QualityHeaderV2> qualityHeader = qualityHeaderService.deleteQualityHeaderForReversalV2(outboundLine.getCompanyCodeId(),
                                outboundLine.getPlantId(), outboundLine.getLanguageId(), outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), refDocNumber,
                                qualityLineData.getQualityInspectionNo(), qualityLineData.getActualHeNo(), loginUserID);
                        log.info("QualityHeader----------Deleted-------> : " + qualityHeader);
                    }
                }

                /*---------------STEP 3------------------------------------
                 * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from QCLINE table and
                 * pass the keys in PICKUPLINE table  and update STATUS_ID = 53
                 */
                // HAREESH 06/09/2022 change from single line delete to multiple line delete since there maybe be multiple records for same parameter
                List<PickupLineV2> pickupLineList = pickupLineService.deletePickupLineForReversalV2(outboundLine.getCompanyCodeId(),
                        outboundLine.getPlantId(), outboundLine.getLanguageId(), outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                log.info("PickupLine----------Deleted-------> : ");

                /*---------------STEP 3.1-----Inventory update-------------------------------
                 * Pass WH_ID/_ITM_CODE/ST_BIN of BIN_CLASS_ID=5/PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE
                 * in INVENTORY table and update INV_QTY as (INV_QTY - DLV_QTY ) and
                 * delete the record if INV_QTY = 0 (Update 1)
                 */
                if (pickupLineList != null && !pickupLineList.isEmpty()) {
                    for (PickupLineV2 pickupLine : pickupLineList) {
//                        InventoryV2 inventory = updateInventory1V2(pickupLine, outboundLineStatusIdBeforeUpdate);

                        //Get pickupheader for inventory update
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.getPickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(),
                                outboundLine.getLanguageId(), outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode());
                        log.info("get pickupHeader : " + pickupHeader);

                        /*---------------STEP 5-----OrderManagement update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPHEADER table
                         * and pass the keys in ORDERMANAGEMENTLINE table and update STATUS_ID as 47
                         */
                        // HAREESH 07/09/2022 change from single line get to multiple line get since there maybe be multiple records for same parameter
                        if (pickupHeader != null) {
                            for (PickupHeaderV2 pickupHeaderData : pickupHeader) {
                                List<OrderManagementLineV2> orderManagementLine = updateOrderManagementLineForReversalV2(pickupHeaderData, loginUserID);
                                log.info("orderManagementLine updated : " + orderManagementLine);
                            }

                        }

                        /*---------------STEP 3.2-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN from PICK_ST_BIN /PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE
                         * in INVENTORY table and update INV_QTY as (INV_QTY + DLV_QTY ) - (Update 2)
                         */
//                        if (inventory != null) {
                        InventoryV2 inventory = inventoryService.getInventoryV2(
                                pickupLine.getCompanyCodeId(), pickupLine.getPlantId(), pickupLine.getLanguageId(),
                                pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(),
                                pickupLine.getItemCode(), pickupLine.getPickedStorageBin(), pickupLine.getManufacturerName());

                        // HAREESH -28-08-2022 change to update allocated qty
                        if (inventory != null && pickupHeader != null) {
//								for (PickupHeader pickupHeaderData : pickupHeader) {
//									Double ALLOC_QTY = (inventory.getAllocatedQuantity() != null ? inventory.getAllocatedQuantity() : 0) + (pickupHeaderData.getPickToQty() != null ? pickupHeaderData.getPickToQty() : 0);
//									inventory.setAllocatedQuantity(ALLOC_QTY);
//                            Double INV_QTY = inventory.getInventoryQuantity() + pickupLine.getPickConfirmQty();
                            Double INV_QTY = (inventory.getInventoryQuantity() != null ? inventory.getInventoryQuantity() : 0) + (pickupLine.getPickConfirmQty() != null ? pickupLine.getPickConfirmQty() : 0);
                            inventory.setInventoryQuantity(INV_QTY);
                            Double ALLOC_QTY = 0D;
                            if (inventory.getAllocatedQuantity() != null) {
                                ALLOC_QTY = inventory.getAllocatedQuantity();
                            }
                            inventory.setReferenceField4(INV_QTY + ALLOC_QTY);
//                                inventory = inventoryV2Repository.save(inventory);
//                                log.info("inventory updated : " + inventory);
                            InventoryV2 newInventoryV2 = new InventoryV2();
                            BeanUtils.copyProperties(inventory, newInventoryV2, CommonUtils.getNullPropertyNames(inventory));
                            newInventoryV2.setUpdatedOn(new Date());
                            newInventoryV2.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 3));
                            InventoryV2 createdInventoryV2 = inventoryV2Repository.save(newInventoryV2);
                            log.info("InventoryV2 created : " + createdInventoryV2);
//								}
                        }
//                        }


                        /*------------------------Record insertion in Outbound Reversal table----------------------------*/
                        /////////RECORD-1/////////////////////////////////////////////////////////////////////////////////
                        for (QualityLineV2 qualityLineData : qualityLine) {
                            String reversalType = "QUALITY";
                            Double reversedQty = qualityLineData.getQualityQty();
                            OutboundReversalV2 createdOutboundReversal = createOutboundReversalV2(warehouse, reversalType, refDocNumber,
                                    qualityLineData.getManufacturerName(), outboundLine.getPartnerCode(), outboundLine.getTargetBranchCode(), itemCode,
                                    qualityLineData.getPickPackBarCode(), reversedQty, 60L, loginUserID,
                                    outboundLine.getSalesOrderNumber(), qualityLineData.getBarcodeId());
                            outboundReversalList.add(createdOutboundReversal);

                            /////////RECORD-2/////////////////////////////////////////////////////////////////////////////////
                            reversalType = "PICKING";
                            reversedQty = pickupLine.getPickConfirmQty();
                            createdOutboundReversal = createOutboundReversalV2(warehouse, reversalType, refDocNumber, outboundLine.getManufacturerName(),
                                    outboundLine.getPartnerCode(), outboundLine.getTargetBranchCode(), itemCode, qualityLineData.getPickPackBarCode(), reversedQty,
                                    outboundLine.getStatusId(), loginUserID, outboundLine.getSalesOrderNumber(), qualityLineData.getBarcodeId());
                            outboundReversalList.add(createdOutboundReversal);
                        }

                        /*-----------------------InventoryMovement----------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 1-----------------------
//                        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
//                        Long BIN_CLASS_ID = 5L;
//                        StorageBinV2 storageBin = mastersService.getStorageBin(
//                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
//                                outboundLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
//                        String movementDocumentNo = outboundLine.getDeliveryOrderNo();
//                        String stBin = storageBin.getStorageBin();
//                        String movementQtyValue = "N";
//                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
//                                movementQtyValue, loginUserID, false);
//                        log.info("InventoryMovement created for update 1-->: " + inventoryMovement);

                        /*----------------------UPDATE-2------------------------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 2-----------------------
                        String movementDocumentNo = pickupLine.getPickupNumber();
                        String stBin = pickupLine.getPickedStorageBin();
                        String movementQtyValue = "P";
                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 2-->: " + inventoryMovement);
                    }


                    //Delete pickupheader after inventory update
                    for (PickupLineV2 pickupLine : pickupLineList) {
                        /*---------------STEP 4-----PickupHeader update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPLINE table
                         * and pass the keys in PICKUPHEADER table and Delete PickUpHeader
                         */
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.deletePickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode(), loginUserID);
                        log.info("pickupHeader deleted : " + pickupHeader);
                    }
                }
            }

            /*-----------------------------Next Process----------------------------------------------------------*/
            // If STATUS_ID = 50 - Reversal of Picking Confirmation
            // HAREESH 27-08-2022 added status id 51
            if (outboundLine.getStatusId() == 50L || outboundLine.getStatusId() == 51L) {
                /*----------------------STEP 1------------------------------------------------
                 * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from OUTBOUNDLINE table and
                 * pass the keys in PICKUPLINE table and update STATUS_ID=53 and Delete the record
                 */
                // HAREESH 25/11/2022 update outboundline
                //Get current status id for inventory update
                Long outboundLineStatusIdBeforeUpdate = outboundLine.getStatusId();
                outboundLine.setStatusId(47L);
                outboundLine = outboundLineV2Repository.save(outboundLine);
                log.info("outboundLine updated : " + outboundLine);

                // HAREESH 07/09/2022 change from single line delete to multiple line delete since there maybe be multiple records for same parameter
                List<PickupLineV2> pickupLineList = pickupLineService.deletePickupLineForReversalV2(
                        outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                        outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                        outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                        outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                if (pickupLineList != null && !pickupLineList.isEmpty()) {
                    for (PickupLineV2 pickupLine : pickupLineList) {
                        //get pickup header
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.getPickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode());
                        log.info("get pickupHeader : " + pickupHeader);

                        List<QualityLineV2> qualityLine = qualityLineService.deleteQualityLineForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(), outboundLine.getLineNumber(),
                                outboundLine.getItemCode(), outboundLine.getManufacturerName(), loginUserID);
                        log.info("QualityLine----------Deleted-------> : " + qualityLine);

                        // DELETE QUALITY_HEADER
                        List<QualityHeaderV2> dbQualityHeader = qualityHeaderService.getInitialQualityHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), outboundLine.getRefDocNumber(),
                                pickupLine.getPickupNumber(), outboundLine.getPartnerCode());
                        if (dbQualityHeader != null && dbQualityHeader.size() > 0) {
                            for (QualityHeaderV2 qualityHeaderData : dbQualityHeader) {
                                QualityHeaderV2 qualityHeader = qualityHeaderService.deleteQualityHeaderV2(
                                        outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                        outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(), refDocNumber,
                                        qualityHeaderData.getQualityInspectionNo(), qualityHeaderData.getActualHeNo(), loginUserID);
                                log.info("QualityHeader----------Deleted-------> : " + qualityHeader);
                            }
                        }

                        /*---------------STEP 3-----OrderManagementLine update-------------------------------
                         * Fetch WH_ID/PRE_OB_NO/REF_DOC_NO/PARTNER_CODE/OB_LINE_NO/ITM_CODE values from PICKUPHEADER table and
                         * pass the keys in ORDERMANAGEMENTLINE table  and update STATUS_ID as 47
                         */
                        // HAREESH 07/09/2022 change from single line get to multiple line get since there maybe be multiple records for same parameter
                        if (pickupHeader != null) {
                            for (PickupHeaderV2 pickupHeaderData : pickupHeader) {
                                List<OrderManagementLineV2> orderManagementLine = updateOrderManagementLineForReversalV2(pickupHeaderData, loginUserID);
                                log.info("orderManagementLine updated : " + orderManagementLine);
                            }
                        }

                        /*---------------STEP 3.1-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN of BIN_CLASS_ID=4/PACK_BARCODE as PICK_PACK_BARCODE of PICKUPLINE in
                         * INVENTORY table and update INV_QTY as (INV_QTY - PICK_CNF_QTY ) and
                         * delete the record If INV_QTY = 0 - (Update 1)
                         */
//                        updateInventory1V2(pickupLine, outboundLineStatusIdBeforeUpdate);

                        /*---------------STEP 3.2-----Inventory update-------------------------------
                         * Pass WH_ID/_ITM_CODE/ST_BIN from PICK_ST_BIN/PACK_BARCODE from PICK_PACK_BARCODE of PICKUPLINE in
                         * INVENTORY table and update INV_QTY as (INV_QTY + PICK_CNF_QTY )- (Update 2)
                         */
                        InventoryV2 inventory = inventoryService.getInventoryV2(pickupLine.getCompanyCodeId(), pickupLine.getPlantId(), pickupLine.getLanguageId(),
                                pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(), pickupLine.getItemCode(), pickupLine.getPickedStorageBin(), pickupLine.getManufacturerName());

                        if (inventory != null) {
                            // HAREESH -28-08-2022 change to update allocated qty
                            Double INV_QTY = (inventory.getInventoryQuantity() != null ? inventory.getInventoryQuantity() : 0) + (pickupLine.getPickConfirmQty() != null ? pickupLine.getPickConfirmQty() : 0);
                            if (INV_QTY < 0) {
                                log.info("inventory qty calculated is less than 0: " + INV_QTY);
                                INV_QTY = Double.valueOf(0);
                            }
                            inventory.setInventoryQuantity(INV_QTY);
                            Double ALLOC_QTY = 0D;
                            if (inventory.getAllocatedQuantity() != null) {
                                ALLOC_QTY = inventory.getAllocatedQuantity();
                            }
                            inventory.setReferenceField4(INV_QTY + ALLOC_QTY);
//                            inventory = inventoryV2Repository.save(inventory);
//                            log.info("inventory updated : " + inventory);
                            InventoryV2 newInventoryV2 = new InventoryV2();
                            BeanUtils.copyProperties(inventory, newInventoryV2, CommonUtils.getNullPropertyNames(inventory));
                            newInventoryV2.setUpdatedOn(new Date());
                            newInventoryV2.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 3));
                            InventoryV2 createdInventoryV2 = inventoryV2Repository.save(newInventoryV2);
                            log.info("InventoryV2 created : " + createdInventoryV2);
                        }

                        /*------------------------Record insertion in Outbound Reversal table----------------------------*/
                        /////////RECORD-1/////////////////////////////////////////////////////////////////////////////////
                        String reversalType = "PICKING";
                        Double reversedQty = pickupLine.getPickConfirmQty();
                        OutboundReversalV2 createdOutboundReversal = createOutboundReversalV2(warehouse, reversalType, refDocNumber,
                                outboundLine.getManufacturerName(), outboundLine.getPartnerCode(), outboundLine.getTargetBranchCode(), itemCode,
                                pickupLine.getPickedPackCode(), reversedQty, outboundLine.getStatusId(), loginUserID,
                                outboundLine.getSalesOrderNumber(), pickupLine.getBarcodeId());
                        outboundReversalList.add(createdOutboundReversal);
                        /****************************************************************************/

                        /*-----------------------InventoryMovement----------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 1-----------------------
//                        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
//                        Long BIN_CLASS_ID = 4L;
//                        StorageBinV2 storageBin = mastersService.getStorageBin(outboundLine.getCompanyCodeId(), outboundLine.getPlantId(),
//                                outboundLine.getLanguageId(), outboundLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
//
//                        String movementDocumentNo = pickupLine.getRefDocNumber();
//                        String stBin = storageBin.getStorageBin();
//                        String movementQtyValue = "N";
//                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
//                                movementQtyValue, loginUserID, false);
//                        log.info("InventoryMovement created for update 1-->: " + inventoryMovement);

                        /*----------------------UPDATE-2------------------------------------------------*/
                        // Inserting record in InventoryMovement------UPDATE 2-----------------------
                        String movementDocumentNo = pickupLine.getPickupNumber();
                        String stBin = pickupLine.getPickedStorageBin();
                        String movementQtyValue = "P";
                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
                                movementQtyValue, loginUserID, false);
                        log.info("InventoryMovement created for update 2-->: " + inventoryMovement);
                    }

                    //Delete pickupheader after inventory update
                    for (PickupLineV2 pickupLine : pickupLineList) {
                        List<PickupHeaderV2> pickupHeader = pickupHeaderService.deletePickupHeaderForReversalV2(
                                outboundLine.getCompanyCodeId(), outboundLine.getPlantId(), outboundLine.getLanguageId(),
                                outboundLine.getWarehouseId(), outboundLine.getPreOutboundNo(),
                                outboundLine.getRefDocNumber(), outboundLine.getPartnerCode(),
                                pickupLine.getPickupNumber(), outboundLine.getLineNumber(), outboundLine.getItemCode(), loginUserID);
                        log.info("pickupHeader deleted : " + pickupHeader);
                    }
                }
            }
        }

        return outboundReversalList;
    }

    /**
     * @param pickupLine
     * @param movementDocumentNo
     * @param storageBin
     * @param movementQtyValue
     * @param loginUserID
     * @param isFromDelivery
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    private InventoryMovement createInventoryMovementV2(PickupLineV2 pickupLine, String movementDocumentNo, String storageBin,
                                                        String movementQtyValue, String loginUserID, boolean isFromDelivery)
            throws IllegalAccessException, InvocationTargetException {
        // Flag "isFromDelivery" is not used anywhere.
        InventoryMovement inventoryMovement = new InventoryMovement();
        BeanUtils.copyProperties(pickupLine, inventoryMovement, CommonUtils.getNullPropertyNames(pickupLine));

        // MVT_TYP_ID
        inventoryMovement.setMovementType(3L);

        // SUB_MVT_TYP_ID
        inventoryMovement.setSubmovementType(2L);

        // PACK_BARCODE
        inventoryMovement.setPackBarcodes(pickupLine.getPickedPackCode());

        // VAR_ID
        inventoryMovement.setVariantCode(1L);

        // VAR_SUB_ID
        inventoryMovement.setVariantSubCode("1");

        // STR_MTD
        inventoryMovement.setStorageMethod("1");

        // STR_NO
        inventoryMovement.setBatchSerialNumber("1");

        // MVT_DOC_NO
        inventoryMovement.setMovementDocumentNo(movementDocumentNo);

        // ST_BIN
        inventoryMovement.setStorageBin(storageBin);

        // MVT_QTY_VAL
        inventoryMovement.setMovementQtyValue(movementQtyValue);

        // MVT_QTY
        inventoryMovement.setMovementQty(pickupLine.getPickConfirmQty());

        // MVT_UOM
        inventoryMovement.setInventoryUom(pickupLine.getPickUom());

        // BAL_OH_QTY
        Double sumOfInvQty = inventoryService.getInventoryQtyCountForInvMmt(
                pickupLine.getCompanyCodeId(),
                pickupLine.getPlantId(),
                pickupLine.getLanguageId(),
                pickupLine.getWarehouseId(),
                pickupLine.getManufacturerName(),
                pickupLine.getItemCode());
        log.info("BalanceOhQty: " + sumOfInvQty);
        if (sumOfInvQty != null) {
            inventoryMovement.setBalanceOHQty(sumOfInvQty);
            Double openQty = sumOfInvQty - pickupLine.getPickConfirmQty();
            inventoryMovement.setReferenceField2(String.valueOf(openQty));
        }
        if (sumOfInvQty == null) {
            inventoryMovement.setBalanceOHQty(0D);
            inventoryMovement.setReferenceField2("0");
        }

        // IM_CTD_BY
        inventoryMovement.setCreatedBy(pickupLine.getPickupConfirmedBy());

        // IM_CTD_ON
        inventoryMovement.setCreatedOn(pickupLine.getPickupCreatedOn());

        inventoryMovement.setManufacturerName(pickupLine.getManufacturerName());
        inventoryMovement.setRefDocNumber(pickupLine.getRefDocNumber());
        inventoryMovement.setCompanyDescription(pickupLine.getCompanyDescription());
        inventoryMovement.setPlantDescription(pickupLine.getPlantDescription());
        inventoryMovement.setWarehouseDescription(pickupLine.getWarehouseDescription());
        inventoryMovement.setBarcodeId(pickupLine.getBarcodeId());
        inventoryMovement.setDescription(pickupLine.getDescription());

        return inventoryMovement;
    }

    /**
     * @param warehouse
     * @param reversalType
     * @param refDocNumber
     * @param partnerCode
     * @param itemCode
     * @param packBarcode
     * @param reversedQty
     * @param statusId
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    private OutboundReversalV2 createOutboundReversalV2(Warehouse warehouse, String reversalType, String refDocNumber, String manufacturerName,
                                                        String partnerCode, String targetBranchCode, String itemCode, String packBarcode,
                                                        Double reversedQty, Long statusId, String loginUserID, String salesOrderNumber, String barcodeId)
            throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
//        AuthToken idmasterAuthToken = authTokenService.getIDMasterServiceAuthToken();
//        StatusId idStatus = idmasterService.getStatus(47L, warehouse.getWarehouseId(), idmasterAuthToken.getAccess_token());
        OutboundReversalV2 newOutboundReversal = new OutboundReversalV2();

        // LANG_ID
        newOutboundReversal.setLanguageId(warehouse.getLanguageId());

        // C_ID - C_ID of the selected REF_DOC_NO
        newOutboundReversal.setCompanyCodeId(warehouse.getCompanyCodeId());

        // PLANT_ID
        newOutboundReversal.setPlantId(warehouse.getPlantId());

        // WH_ID
        newOutboundReversal.setWarehouseId(warehouse.getWarehouseId());
        newOutboundReversal.setTargetBranchCode(targetBranchCode);

        // OB_REVERSAL_NO
        /*
         * Pass WH_ID - User logged in WH_ID and NUM_RAN_CODE = 13  in NUMBERRANGE table and
         * fetch NUM_RAN_CURRENT value of FISCALYEAR=CURRENT YEAR and add +1 and insert
         */
        long NUM_RAN_CODE = 13;
        String OB_REVERSAL_NO = getNextRangeNumber(NUM_RAN_CODE, warehouse.getCompanyCodeId(), warehouse.getPlantId(), warehouse.getLanguageId(), warehouse.getWarehouseId());
        log.info("OB_REVERSAL_NO :" + OB_REVERSAL_NO);
        newOutboundReversal.setOutboundReversalNo(OB_REVERSAL_NO);

        // REVERSAL_TYPE
        newOutboundReversal.setReversalType(reversalType);

        // REF_DOC_NO
        newOutboundReversal.setRefDocNumber(refDocNumber);

        // PARTNER_CODE
        newOutboundReversal.setPartnerCode(partnerCode);

        // ITM_CODE
        newOutboundReversal.setItemCode(itemCode);
        newOutboundReversal.setManufacturerName(manufacturerName);
        newOutboundReversal.setSalesOrderNumber(salesOrderNumber);
        newOutboundReversal.setBarcodeId(barcodeId);

        // PACK_BARCODE
        newOutboundReversal.setPackBarcode(packBarcode);

        // REV_QTY
        newOutboundReversal.setReversedQty(reversedQty);

        // STATUS_ID
        newOutboundReversal.setStatusId(statusId);
        statusDescription = stagingLineV2Repository.getStatusDescription(statusId, warehouse.getLanguageId());
        newOutboundReversal.setReferenceField10(statusDescription);
        newOutboundReversal.setStatusDescription(statusDescription);

        IKeyValuePair description = stagingLineV2Repository.getDescription(warehouse.getCompanyCodeId(),
                warehouse.getLanguageId(),
                warehouse.getPlantId(),
                warehouse.getWarehouseId());

        newOutboundReversal.setCompanyDescription(description.getCompanyDesc());
        newOutboundReversal.setPlantDescription(description.getPlantDesc());
        newOutboundReversal.setWarehouseDescription(description.getWarehouseDesc());

        OutboundReversalV2 outboundReversal =
                outboundReversalService.createOutboundReversalV2(newOutboundReversal, loginUserID);
        log.info("OutboundReversal created : " + outboundReversal);
        return outboundReversal;
    }


    /**
     * @param pickupHeader
     * @param loginUserID
     * @return
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    private OrderManagementLine updateOrderManagementLineV2(PickupHeader pickupHeader, String loginUserID) throws IllegalAccessException, InvocationTargetException, java.text.ParseException {
        UpdateOrderManagementLine updateOrderManagementLine = new UpdateOrderManagementLine();
        updateOrderManagementLine.setPickupNumber(null);
        updateOrderManagementLine.setStatusId(43L);

        //HAREESH - 27-08-2022 pickup number null update was reflected due to bean util null property ignore , so wrote the method here and manually set pickupnumber to null
//		OrderManagementLine orderManagementLine = orderManagementLineService.updateOrderManagementLine(pickupHeader.getWarehouseId(), pickupHeader.getPreOutboundNo(),
//				pickupHeader.getRefDocNumber(), pickupHeader.getPartnerCode(), pickupHeader.getLineNumber(),
//				pickupHeader.getItemCode(), loginUserID, updateOrderManagementLine);

        List<OrderManagementLine> dbOrderManagementLines = orderManagementLineService.getOrderManagementLine(pickupHeader.getWarehouseId(), pickupHeader.getPreOutboundNo(),
                pickupHeader.getRefDocNumber(), pickupHeader.getPartnerCode(), pickupHeader.getLineNumber(), pickupHeader.getItemCode());
        OrderManagementLine updatedOrderManagementLine = null;
        for (OrderManagementLine dbOrderManagementLine : dbOrderManagementLines) {
            BeanUtils.copyProperties(updateOrderManagementLine, dbOrderManagementLine, CommonUtils.getNullPropertyNames(updateOrderManagementLine));
            dbOrderManagementLine.setPickupUpdatedBy(loginUserID);
            dbOrderManagementLine.setPickupNumber(null);
            dbOrderManagementLine.setStatusId(43L);
            dbOrderManagementLine.setPickupUpdatedOn(new Date());
            updatedOrderManagementLine = orderManagementLineRepository.save(dbOrderManagementLine);
            log.info("OrderManagementLine updated : " + updatedOrderManagementLine);
        }
        return updatedOrderManagementLine;
    }

    /**
     * @param pickupHeader
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    private List<OrderManagementLineV2> updateOrderManagementLineForReversalV2(PickupHeaderV2 pickupHeader, String loginUserID) throws IllegalAccessException, InvocationTargetException {
        //HAREESH - 27-08-2022 pickup number null update was reflected due to bean util null property ignore , so wrote the method here and manually set pickupnumber to null

        List<OrderManagementLineV2> dbOrderManagementLine = orderManagementLineService.getListOrderManagementLineV2(
                pickupHeader.getCompanyCodeId(), pickupHeader.getPlantId(), pickupHeader.getLanguageId(),
                pickupHeader.getWarehouseId(), pickupHeader.getPreOutboundNo(),
                pickupHeader.getRefDocNumber(), pickupHeader.getPartnerCode(), pickupHeader.getLineNumber(),
                pickupHeader.getItemCode());
//        AuthToken idmasterAuthToken = authTokenService.getIDMasterServiceAuthToken();
//        StatusId idStatus = idmasterService.getStatus(47L, pickupHeader.getWarehouseId(), idmasterAuthToken.getAccess_token());
        statusDescription = stagingLineV2Repository.getStatusDescription(47L, pickupHeader.getLanguageId());
        if (dbOrderManagementLine != null && !dbOrderManagementLine.isEmpty()) {
            List<OrderManagementLineV2> orderManagementLineList = new ArrayList<>();
            dbOrderManagementLine.forEach(data -> {
                data.setPickupUpdatedBy(loginUserID);
                data.setPickupNumber(null);
                data.setAllocatedQty(0D);                        // HAREESH 25/11/2022
                data.setStatusId(47L);
                data.setReferenceField7(statusDescription);    // ref_field_7
                data.setStatusDescription(statusDescription);
                data.setPickupUpdatedOn(new Date());
                orderManagementLineList.add(data);
            });

            List<OrderManagementLineV2> orderManagementLine = orderManagementLineV2Repository.saveAll(orderManagementLineList);
            log.info("OrderManagementLine updated : " + orderManagementLine);
            if (orderManagementLine.size() > 1) {
                log.info("Delete OrderManagementLines if more that one line : ");
                int i = 0;
                List<OrderManagementLineV2> deleteOrderManagementLineList = new ArrayList<>();
                for (OrderManagementLineV2 line : orderManagementLine) {
                    if (i != 0) {
                        line.setDeletionIndicator(1L);
                        deleteOrderManagementLineList.add(line);
                    }
                    i++;
                }
                log.info("OrderManagementLines for delete : " + deleteOrderManagementLineList);
                orderManagementLineV2Repository.saveAll(deleteOrderManagementLineList);
                log.info("OrderManagementLines deleted : ");
            }
            return orderManagementLine;
        } else {
            return null;
        }
    }

    /**
     * @param pickupLine
     * @param loginUserID
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    private PickupHeader updatePickupHeaderV2(PickupLine pickupLine, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        UpdatePickupHeader updatePickupHeader = new UpdatePickupHeader();
        updatePickupHeader.setStatusId(53L);
        PickupHeader pickupHeader = pickupHeaderService.updatePickupHeader(pickupLine.getWarehouseId(),
                pickupLine.getPreOutboundNo(), pickupLine.getRefDocNumber(), pickupLine.getPartnerCode(),
                pickupLine.getPickupNumber(), pickupLine.getLineNumber(), pickupLine.getItemCode(),
                loginUserID, updatePickupHeader);
        log.info("pickupHeader updated : " + pickupHeader);
        return pickupHeader;
    }

    /**
     * @param pickupLine
     * @param
     * @return
     */
    private InventoryV2 updateInventory1V2(PickupLineV2 pickupLine, Long statusId) {
        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        Long BIN_CLASS_ID = 5L;
        if (statusId == 50L) {
            BIN_CLASS_ID = 4L;
        }
        StorageBinV2 storageBin = mastersService.getStorageBin(pickupLine.getCompanyCodeId(), pickupLine.getPlantId(), pickupLine.getLanguageId(),
                pickupLine.getWarehouseId(), BIN_CLASS_ID, authTokenForMastersService.getAccess_token());

        InventoryV2 inventory = inventoryService.getInventoryV2(pickupLine.getCompanyCodeId(), pickupLine.getPlantId(), pickupLine.getLanguageId(),
                pickupLine.getWarehouseId(), pickupLine.getPickedPackCode(), pickupLine.getItemCode(), storageBin.getStorageBin());
        if (inventory != null) {
            Double INV_QTY = inventory.getInventoryQuantity() - pickupLine.getPickConfirmQty();
            inventory.setInventoryQuantity(INV_QTY);

            // INV_QTY > 0 then, update Inventory Table
//            inventory = inventoryV2Repository.save(inventory);
//            log.info("Inventory updated : " + inventory);
            InventoryV2 newInventoryV2 = new InventoryV2();
            BeanUtils.copyProperties(inventory, newInventoryV2, CommonUtils.getNullPropertyNames(inventory));
            inventory.setInventoryId(System.currentTimeMillis());
            InventoryV2 createdInventoryV2 = inventoryV2Repository.save(newInventoryV2);
            log.info("InventoryV2 created : " + createdInventoryV2);

            if (INV_QTY == 0) {
                log.info("inventory record is deleted...");
            }
        }
        return inventory;
    }

    /**
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param lineNumber
     * @param itemCode
     * @param deliveryQty
     * @param deliveryOrderNo
     * @param statusId
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public boolean updateOutboundLineByQLCreateProc(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                    String preOutboundNo, String refDocNumber, String partnerCode, Long lineNumber,
                                                    String itemCode, Double deliveryQty, String deliveryOrderNo, Long statusId, String statusDescription)
            throws IllegalAccessException, InvocationTargetException {
        log.info("------updateOutboundLineByProc--@@@@@@-----> : " + companyCodeId + "," + plantId + "," + languageId + "," + warehouseId + "," +
                preOutboundNo + "," + refDocNumber + "," + partnerCode + "," + lineNumber + "," +
                itemCode + "," + deliveryQty + "," + deliveryOrderNo + "," + statusDescription + "," + statusId);

        outboundLineV2Repository.updateOBlineByQLCreateProcedure(companyCodeId, plantId, languageId, warehouseId,
                preOutboundNo, refDocNumber, partnerCode, lineNumber,
                itemCode, deliveryQty, deliveryOrderNo, statusDescription, statusId);
        log.info("------updateOutboundLineByProc-------> : " + statusId + " updated...");
        return true;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws ParseException
     */
    public List<StockMovementReport> findLinesForStockMovementV2(SearchOutboundLineV2 searchOutboundLine)
            throws ParseException {
        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }
            if (searchOutboundLine.getManufacturerName() == null || searchOutboundLine.getManufacturerName().isEmpty()) {
                searchOutboundLine.setManufacturerName(null);
            }

            log.info("searchOutboundLine.getWarehouseId() :  " + searchOutboundLine.getWarehouseId());
            List<StockMovementReportImpl> allLineData = new ArrayList<>();
            List<StockMovementReportImpl> outboundLineSearchResults =
                    pickupLineV2Repository.findPickupLineForStockMovement(searchOutboundLine.getItemCode(),
                            searchOutboundLine.getManufacturerName(),
                            searchOutboundLine.getWarehouseId(),
                            searchOutboundLine.getCompanyCodeId(),
                            searchOutboundLine.getPlantId(),
                            searchOutboundLine.getLanguageId(),
                            50L, searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            List<StockMovementReportImpl> inboundLineSearchResults =
                    inboundLineV2Repository.findInboundLineForStockMovement(searchOutboundLine.getItemCode(),
                            searchOutboundLine.getManufacturerName(),
                            searchOutboundLine.getWarehouseId(),
                            searchOutboundLine.getCompanyCodeId(),
                            searchOutboundLine.getPlantId(),
                            searchOutboundLine.getLanguageId(),
                            Arrays.asList(24L), searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            List<StockMovementReportImpl> stockAdjustmentSearchResults =
                    inventoryMovementRepository.findStockAdjustmentForStockMovement(searchOutboundLine.getItemCode(),
                            searchOutboundLine.getManufacturerName(),
                            searchOutboundLine.getWarehouseId(),
                            searchOutboundLine.getCompanyCodeId(),
                            searchOutboundLine.getPlantId(),
                            searchOutboundLine.getLanguageId(), searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            allLineData.addAll(outboundLineSearchResults);
            allLineData.addAll(inboundLineSearchResults);
            allLineData.addAll(stockAdjustmentSearchResults);

            List<StockMovementReport> stockMovementReports = new ArrayList<>();
            allLineData.forEach(data -> {
                StockMovementReport stockMovementReport = new StockMovementReport();
                BeanUtils.copyProperties(data, stockMovementReport, CommonUtils.getNullPropertyNames(data));
                if (data.getConfirmedOn() == null) {
                    Date date = inboundLineV2Repository.findDateFromPutawayLine(stockMovementReport.getDocumentNumber(),
                            stockMovementReport.getItemCode(), stockMovementReport.getManufacturerSKU(),
                            stockMovementReport.getWarehouseId(),
                            stockMovementReport.getCompanyCodeId(),
                            stockMovementReport.getPlantId(),
                            stockMovementReport.getLanguageId());
                    stockMovementReport.setConfirmedOn(date);
                }
                stockMovementReports.add(stockMovementReport);
            });
            log.info("stockMovementReports :  " + stockMovementReports);
//            stockMovementReports.sort(Comparator.comparing(StockMovementReport::getConfirmedOn));
            return stockMovementReports;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @param searchOutboundLine
     * @return
     * @throws Exception
     */
    public List<StockMovementReport> findLinesForStockMovementV3(SearchOutboundLineV2 searchOutboundLine) throws Exception {
        try {
            if (searchOutboundLine.getFromDeliveryDate() != null && searchOutboundLine.getToDeliveryDate() != null) {
                Date[] dates = DateUtils.addTimeToDatesForSearch(searchOutboundLine.getFromDeliveryDate(),
                        searchOutboundLine.getToDeliveryDate());
                searchOutboundLine.setFromDeliveryDate(dates[0]);
                searchOutboundLine.setToDeliveryDate(dates[1]);
            }
            if (searchOutboundLine.getManufacturerName() == null || searchOutboundLine.getManufacturerName().isEmpty()) {
                searchOutboundLine.setManufacturerName(null);
            }

            log.info("searchOutboundLine.getWarehouseId() :  " + searchOutboundLine.getWarehouseId());
            List<StockMovementReportImpl> allLineData = new ArrayList<>();
            List<StockMovementReportImpl> outboundLineSearchResults =
                    pickupLineV2Repository.findPickupLineForStockMovement(searchOutboundLine.getItemCode(),
                            searchOutboundLine.getManufacturerName(),
                            searchOutboundLine.getWarehouseId(),
                            searchOutboundLine.getCompanyCodeId(),
                            searchOutboundLine.getPlantId(),
                            searchOutboundLine.getLanguageId(),
                            59L, searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            List<StockMovementReportImpl> inboundLineSearchResults =
                    inboundLineV2Repository.findInboundLineForStockMovement(searchOutboundLine.getItemCode(),
                            searchOutboundLine.getManufacturerName(),
                            searchOutboundLine.getWarehouseId(),
                            searchOutboundLine.getCompanyCodeId(),
                            searchOutboundLine.getPlantId(),
                            searchOutboundLine.getLanguageId(),
                            Arrays.asList(24L), searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            List<StockMovementReportImpl> stockAdjustmentSearchResults =
                    inventoryMovementRepository.findStockAdjustmentForStockMovement(searchOutboundLine.getItemCode(),
                            searchOutboundLine.getManufacturerName(),
                            searchOutboundLine.getWarehouseId(),
                            searchOutboundLine.getCompanyCodeId(),
                            searchOutboundLine.getPlantId(),
                            searchOutboundLine.getLanguageId(), searchOutboundLine.getFromDeliveryDate(), searchOutboundLine.getToDeliveryDate());

            allLineData.addAll(outboundLineSearchResults);
            allLineData.addAll(inboundLineSearchResults);
            allLineData.addAll(stockAdjustmentSearchResults);

            List<StockMovementReport> stockMovementReports = new ArrayList<>();
            allLineData.forEach(data -> {
                StockMovementReport stockMovementReport = new StockMovementReport();
                BeanUtils.copyProperties(data, stockMovementReport, CommonUtils.getNullPropertyNames(data));
                if (data.getConfirmedOn() == null) {
                    Date date = inboundLineV2Repository.findDateFromPutawayLine(stockMovementReport.getDocumentNumber(),
                            stockMovementReport.getItemCode(), stockMovementReport.getManufacturerSKU(),
                            stockMovementReport.getWarehouseId(),
                            stockMovementReport.getCompanyCodeId(),
                            stockMovementReport.getPlantId(),
                            stockMovementReport.getLanguageId());
                    stockMovementReport.setConfirmedOn(date);
                }
                stockMovementReports.add(stockMovementReport);
            });
            log.info("stockMovementReports :  " + stockMovementReports);
//            stockMovementReports.sort(Comparator.comparing(StockMovementReport::getConfirmedOn));
            return stockMovementReports;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }


    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public List<OutboundLineV2> deliveryConfirmationV2(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                       String preOutboundNo, String refDocNumber, String partnerCode, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        /*--------------------OutboundLine-Check---------------------------------------------------------------------------*/
        List<Long> statusIds = Arrays.asList(59L);
        long outboundLineProcessedCount = getOutboundLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIds);
        log.info("outboundLineProcessedCount : " + outboundLineProcessedCount);
        boolean isAlreadyProcessed = (outboundLineProcessedCount > 0 ? true : false);
        log.info("outboundLineProcessed Already Processed? : " + isAlreadyProcessed);
        if (isAlreadyProcessed) {
            throw new BadRequestException("Order is already processed.");
        }

        /*--------------------OrderManagementLine-Check---------------------------------------------------------------------*/
        // OrderManagementLine checking for STATUS_ID - 42L, 43L
        long orderManagementLineCount = orderManagementLineService.getOrderManagementLineV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, Arrays.asList(42L, 43L));
        boolean isConditionMet = (orderManagementLineCount > 0 ? true : false);
        log.info("orderManagementLineCount ---- isConditionMet : " + isConditionMet);
        if (isConditionMet) {
            throw new BadRequestException("OrderManagementLine is not completely Processed.");
        }

        /*--------------------PickupHeader-Check---------------------------------------------------------------------*/
        // PickupHeader checking for STATUS_ID - 48
        long pickupHeaderCount = pickupHeaderService.getPickupHeaderCountForDeliveryConfirmationV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 48L);
        isConditionMet = (pickupHeaderCount > 0 ? true : false);
        log.info("pickupHeaderCount ---- isConditionMet : " + isConditionMet);
        if (isConditionMet) {
            throw new BadRequestException("Pickup is not completely Processed.");
        }

        // QualityHeader checking for STATUS_ID - 54
        long qualityHeaderCount = qualityHeaderService.getQualityHeaderCountForDeliveryConfirmationV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 54L);
        isConditionMet = (qualityHeaderCount > 0 ? true : false);
        log.info("qualityHeaderCount ---- isConditionMet : " + isConditionMet);
        if (isConditionMet) {
            throw new BadRequestException("Quality check is not completely Processed.");
        }

        //----------------------------------------------------------------------------------------------------------
//        List<Long> statusIdsToBeChecked = Arrays.asList(57L, 47L, 51L, 41L);
        List<Long> statusIdsToBeChecked = Arrays.asList(57L, 47L, 51L);
        long outboundLineListCount = getOutboundLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, statusIdsToBeChecked);
        log.info("outboundLineListCount : " + outboundLineListCount);
        isConditionMet = (outboundLineListCount > 0 ? true : false);
        log.info("isConditionMet : " + isConditionMet);

        if (!isConditionMet) {
            throw new BadRequestException("OutboundLine: Order is not completely Processed.");
        } else {
            log.info("Order can be Processed.");
        }

        try {
            Long STATUS_ID_59 = 59L;
            List<Long> statusId57 = Arrays.asList(57L);
            statusDescription = stagingLineV2Repository.getStatusDescription(STATUS_ID_59, languageId);
            List<OutboundLineV2> outboundLineByStatus57List = findOutboundLineByStatusV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, statusId57);

            // ----------------OutboundLine update-----------------------------------------------------------------------------------------
            List<Long> lineNumbers = outboundLineByStatus57List.stream().map(OutboundLine::getLineNumber).collect(Collectors.toList());
            List<String> itemCodes = outboundLineByStatus57List.stream().map(OutboundLine::getItemCode).collect(Collectors.toList());
            Date deliveryConfirmedOn = new Date();
            outboundLineV2Repository.updateOutboundLineStatusV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription, lineNumbers, deliveryConfirmedOn);
            log.info("OutboundLine updated ");

            //----------------Outbound Header update----------------------------------------------------------------------------------------
            log.info("c_id, plant_id, lang_id, wh_id, ref_doc_no, status_id, Status_desc, date:---->OBH Update----> "
                    + companyCodeId + "," + plantId + "," + languageId + "," + warehouseId + "," + refDocNumber + "," + STATUS_ID_59 + "," + statusDescription + "," + new Date());
            outboundHeaderV2Repository.updateOutboundHeaderStatusNewV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription, new Date());
            OutboundHeaderV2 isOrderConfirmedOutboundHeader = outboundHeaderService.getOutboundHeaderV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber);
            log.info("OutboundHeader updated----1---> : " + isOrderConfirmedOutboundHeader.getRefDocNumber() + "---" + isOrderConfirmedOutboundHeader.getStatusId());
            if (isOrderConfirmedOutboundHeader.getStatusId() != 59L) {
                log.info("OutboundHeader is still updated not updated.");
                log.info("Updating again OutboundHeader.");
                isOrderConfirmedOutboundHeader.setStatusId(STATUS_ID_59);
                isOrderConfirmedOutboundHeader.setStatusDescription(statusDescription);
                isOrderConfirmedOutboundHeader.setUpdatedBy(loginUserID);
                isOrderConfirmedOutboundHeader.setUpdatedOn(new Date());
                isOrderConfirmedOutboundHeader.setDeliveryConfirmedOn(new Date());
                outboundHeaderV2Repository.saveAndFlush(isOrderConfirmedOutboundHeader);
                log.info("OutboundHeader updated---2---> : " + isOrderConfirmedOutboundHeader.getRefDocNumber() + "---" + isOrderConfirmedOutboundHeader.getStatusId());
            }

            //----------------Preoutbound Line----------------------------------------------------------------------------------------------
            preOutboundLineV2Repository.updatePreOutboundLineStatusV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription);
            log.info("PreOutbound Line updated");

            //----------------Preoutbound Header--------------------------------------------------------------------------------------------
            preOutboundHeaderV2Repository.updatePreOutboundHeaderStatusV2(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription);
            log.info("PreOutbound Header updated");

            //----------------OrderManagement Line--------------------------------------------------------------------------------------------
            orderManagementLineV2Repository.updateOrderManagementLineStatus(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription);
            log.info("OrderManagement Line updated");

            /*-----------------Inventory Updates---------------------------*/
//                List<QualityLineV2> dbQualityLine = qualityLineService.getQualityLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumbers, itemCodes);
//                Long BIN_CL_ID = 5L;
//                for (QualityLineV2 qualityLine : dbQualityLine) {
//                    //------------Update Lock applied---------------------------------------------------------------------------------
//                    List<InventoryV2> inventoryList = inventoryService.getInventoryForDeliveryConfirmationV2(
//                            qualityLine.getCompanyCodeId(), qualityLine.getPlantId(), qualityLine.getLanguageId(), qualityLine.getWarehouseId(),
//                            qualityLine.getItemCode(), qualityLine.getPickPackBarCode(), BIN_CL_ID);
//                    for (InventoryV2 inventory : inventoryList) {
//                        Double INV_QTY = inventory.getInventoryQuantity() - qualityLine.getQualityQty();
//
//                        if (INV_QTY < 0) {
//                            INV_QTY = 0D;
//                        }
//
//                        if (INV_QTY >= 0) {
//                            inventory.setInventoryQuantity(INV_QTY);
//                            // INV_QTY > 0 then, update Inventory Table
////                            inventory = inventoryV2Repository.save(inventory);
//                            InventoryV2 newInventoryV2 = new InventoryV2();
//                            BeanUtils.copyProperties(inventory, newInventoryV2, CommonUtils.getNullPropertyNames(inventory));
//                            newInventoryV2.setInventoryId(System.currentTimeMillis());
//                            InventoryV2 createdInventoryV2 = inventoryV2Repository.save(newInventoryV2);
//                            log.info("InventoryV2 created : " + createdInventoryV2);
//                        }
//                    }
//                    log.info("Inventory updated");
//                }

            /*-------------------Inserting record in InventoryMovement-------------------------------------*/
//                Long BIN_CLASS_ID = 5L;
//                AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
//                StorageBinV2 storageBin = mastersService.getStorageBin(companyCodeId, plantId, languageId, warehouseId, BIN_CLASS_ID, authTokenForMastersService.getAccess_token());
//                String movementDocumentNo = refDocNumber;
//                String stBin = storageBin.getStorageBin();
//                String movementQtyValue = "N";

//                List<PickupLineV2> dbPickupLine = pickupLineService.getPickupLineV2(companyCodeId, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, partnerCode, lineNumbers, itemCodes);
//                log.info("dbPickupLine: " + dbPickupLine.size());
//                if (dbPickupLine != null) {
//                    List<InventoryMovement> newInventoryMovementList = new ArrayList<>();
//                    for (PickupLineV2 pickupLine : dbPickupLine) {
//                        InventoryMovement inventoryMovement = createInventoryMovementV2(pickupLine, movementDocumentNo, stBin,
//                                movementQtyValue, loginUserID, true);
//                        newInventoryMovementList.add(inventoryMovement);
//                    }
//                    if (newInventoryMovementList.size() > 0) {
//                        inventoryMovementRepository.saveAll(newInventoryMovementList);
//                        log.info("InventoryMovement list created.");
//                    }
//                }
            return outboundLineByStatus57List;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param itemCode
     * @param manufacturerName
     * @return
     */
    public List<OutboundLineV2> getOutBoundLineForPickListCancellationV2(String companyCodeId, String plantId, String languageId,
                                                                         String warehouseId, String refDocNumber, String itemCode, String manufacturerName) {
        List<OutboundLineV2> outboundLineV2List = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndItemCodeAndManufacturerNameAndDeletionIndicator(
                companyCodeId, plantId, languageId, warehouseId, refDocNumber, itemCode, manufacturerName, 0L);
        log.info("PickList Cancellation - OutboundLine : " + outboundLineV2List);
        return outboundLineV2List;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @return
     */
    public List<OutboundLineV2> getOutBoundLineForPickListCancellationV2(String companyCodeId, String plantId, String languageId,
                                                                         String warehouseId, String refDocNumber) {
        List<OutboundLineV2> outboundLineV2List = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndDeletionIndicator(
                companyCodeId, plantId, languageId, warehouseId, refDocNumber, 0L);
        log.info("PickList Cancellation - OutboundLine : " + outboundLineV2List);
        return outboundLineV2List;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param loginUserID
     * @return
     * @throws Exception
     */
    //Delete OutBoundLine
    public List<OutboundLineV2> deleteOutBoundLine(String companyCodeId, String plantId, String languageId,
                                                   String warehouseId, String refDocNumber, String preOutboundNo, String loginUserID) throws Exception {

        List<OutboundLineV2> outboundLineV2List = new ArrayList<>();
        List<OutboundLineV2> dbOutBoundLine = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndPreOutboundNoAndDeletionIndicator(
                companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 0L);
        log.info("PickList Cancellation - OutboundLine : " + dbOutBoundLine);
        if (dbOutBoundLine != null && !dbOutBoundLine.isEmpty()) {
            for (OutboundLineV2 outboundLineV2 : dbOutBoundLine) {
                outboundLineV2.setDeletionIndicator(1L);
                outboundLineV2.setUpdatedBy(loginUserID);
                outboundLineV2.setUpdatedOn(new Date());
                OutboundLineV2 outboundLine = outboundLineV2Repository.save(outboundLineV2);
                outboundLineV2List.add(outboundLine);
            }
        }
        return outboundLineV2List;
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param loginUserID
     * @return
     */
    public List<OutboundLineInterim> deleteOutboundLineInterimForPickListCancellationV2(String companyCodeId, String plantId, String languageId,
                                                                                        String warehouseId, String refDocNumber, String preOutboundNo, String loginUserID) {
        List<OutboundLineInterim> listOutboundLineInterim = outboundLineInterimRepository.
                findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndPreOutboundNoAndDeletionIndicator(
                        companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 0L);
        log.info("PickList Cancellation - OutboundLine Interim: " + listOutboundLineInterim);
        if (listOutboundLineInterim != null && !listOutboundLineInterim.isEmpty()) {
            listOutboundLineInterim.forEach(data -> {
                data.setDeletionIndicator(1L);
                data.setUpdatedBy(loginUserID);
                data.setUpdatedOn(new Date());
            });
            return outboundLineInterimRepository.saveAll(listOutboundLineInterim);
        }
        return listOutboundLineInterim;
    }

    /**
     * Pick List cancel
     *
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @return
     */
    public List<OutboundLineV2> getPLCOutBoundLine(String companyCodeId, String plantId, String languageId,
                                                   String warehouseId, String refDocNumber, String preOutboundNo) {
        List<OutboundLineV2> outboundLineV2List = outboundLineV2Repository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndPreOutboundNoAndDeletionIndicator(
                companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 0L);
        log.info("PickList Cancellation - OutboundLine : " + outboundLineV2List);
        return outboundLineV2List;
    }

    /**
     * @param deliveryConfirmationV3
     * @throws Exception
     */
    public void validateDeliveryConfirmationV3(DeliveryConfirmationV3 deliveryConfirmationV3) throws Exception {
        try {
            List<DeliveryConfirmationLineV3> lines = deliveryConfirmationV3.getLines();
            if (lines != null && !lines.isEmpty()) {
                //Validate Delivery confirmation Template
                DeliveryConfirmationImplV3 deliveryConfirmationImpl = deliveryConfirmationValidationV3(lines);
                log.info("delivery validation completed..!");
                deliveryConfirmationV3.setLines(deliveryConfirmationImpl.getDeliveryConfirmationLines());
                deliveryConfirmationV3(deliveryConfirmationV3, deliveryConfirmationImpl.getProposedBarcodes());
            }
        } catch (Exception e) {
            log.error("Exception validation deliveryConfirmation! " + e.getMessage());
            throw e;
        }
    }

    /**
     * Modified for SAP orders - 30/06/2025
     * Aakash vinayak
     *
     * @param deliveryConfirmationV3
     * @throws Exception
     */
    public void validateDeliveryConfirmationV4(DeliveryConfirmationV3 deliveryConfirmationV3) throws Exception {
        try {
            List<DeliveryConfirmationLineV3> lines = deliveryConfirmationV3.getLines();
            if (lines != null && !lines.isEmpty()) {
                //Validate Delivery confirmation Template
                DeliveryConfirmationImplV3 deliveryConfirmationImpl = deliveryConfirmationValidationV3(lines);
                log.info("delivery validation completed..!");
                deliveryConfirmationV3.setLines(deliveryConfirmationImpl.getDeliveryConfirmationLines());
                deliveryConfirmationV4(deliveryConfirmationV3, deliveryConfirmationImpl.getProposedBarcodes());
            }
        } catch (Exception e) {
            log.error("Exception validation deliveryConfirmation! " + e.getMessage());
            throw e;
        }
    }

    /**
     * @param deliveryConfirmationV3
     * @throws Exception
     */
    public void deliveryConfirmationV3(DeliveryConfirmationV3 deliveryConfirmationV3,
                                       List<IKeyValuePair> proposedBarcodeIds) throws Exception {
        String companyCode = deliveryConfirmationV3.getCompanyCodeId();
        String plantId = deliveryConfirmationV3.getPlantId();
        String languageId = deliveryConfirmationV3.getLanguageId();
        String warehouseId = deliveryConfirmationV3.getWarehouseId();
        String loginUserId = deliveryConfirmationV3.getLoginUserId() != null ? deliveryConfirmationV3.getLoginUserId() : WK;
        String refDocNumber = null;
        String preOutboundNo = null;
        List<FetchImpl> orderList = new ArrayList<>();

        try {
            List<DeliveryConfirmationLineV3> lines = deliveryConfirmationV3.getLines();
            List<DeliveryConfirmationLineV3> pickedBarcodeIdLines = new ArrayList<>();

            /*--------------------------------Inventory Updates---------------------------------------------------*/
            if (lines != null && !lines.isEmpty()) {

                // Validate Delivery confirmation Template
//                List<IKeyValuePair> proposedBarcodeIds = validateDeliveryConfirmationV3(lines);

                for (DeliveryConfirmationLineV3 deliveryLine : lines) {
                    log.info("------deliveryLine----------> :" + deliveryLine);
                    OutboundHeaderV2 outboundHeader = outboundHeaderService.getOutboundHeaderV3(deliveryLine.getOutbound());
                    companyCode = outboundHeader.getCompanyCodeId();
                    plantId = outboundHeader.getPlantId();
                    languageId = outboundHeader.getLanguageId();
                    warehouseId = outboundHeader.getWarehouseId();
                    refDocNumber = outboundHeader.getRefDocNumber();
                    preOutboundNo = outboundHeader.getPreOutboundNo();
                    String customerId = outboundHeader.getCustomerId();
                    String barcodeId = deliveryLine.getHuSerialNo();
                    String itemCode = deliveryLine.getSkuCode();
                    double PICK_QTY = deliveryLine.getPickedQty() != null ? deliveryLine.getPickedQty() : 0;

                    boolean pass = proposedBarcodeIds.stream()
                            .anyMatch(n -> n.getItemCode().equalsIgnoreCase(deliveryLine.getSkuCode())
                                    && n.getBarcodeId().equalsIgnoreCase(deliveryLine.getHuSerialNo()));
                    log.info("ProposedBarcodeId: " + pass);

                    if (pass) {
                        createPickupLineForProposedPickupHeader(companyCode, plantId, languageId, warehouseId,
                                refDocNumber, preOutboundNo, customerId, barcodeId, itemCode, PICK_QTY, loginUserId);
                    } else {
                        pickedBarcodeIdLines.add(deliveryLine);
                    }
                    FetchImpl fetch = new FetchImpl();
                    fetch.setRefDocNumber(refDocNumber);
                    fetch.setPreOutboundNo(preOutboundNo);
                    orderList.add(fetch);
                }

                log.info("PickedBarcodeIds: " + pickedBarcodeIdLines);
                if (pickedBarcodeIdLines != null && !pickedBarcodeIdLines.isEmpty()) {
                    for (DeliveryConfirmationLineV3 deliveryLine : pickedBarcodeIdLines) {
                        OutboundHeaderV2 outboundHeader = outboundHeaderService
                                .getOutboundHeaderV3(deliveryLine.getOutbound());
                        companyCode = outboundHeader.getCompanyCodeId();
                        plantId = outboundHeader.getPlantId();
                        languageId = outboundHeader.getLanguageId();
                        warehouseId = outboundHeader.getWarehouseId();
                        refDocNumber = outboundHeader.getRefDocNumber();
                        preOutboundNo = outboundHeader.getPreOutboundNo();
                        String customerId = outboundHeader.getCustomerId();
                        String barcodeId = deliveryLine.getHuSerialNo();
                        String itemCode = deliveryLine.getSkuCode();
                        double PICK_QTY = deliveryLine.getPickedQty() != null ? deliveryLine.getPickedQty() : 0;
                        createPickupLineForPickedBarcodeId(companyCode, plantId, languageId, warehouseId, refDocNumber,
                                preOutboundNo, customerId, barcodeId, itemCode, PICK_QTY, loginUserId);
                    }
                }

                if (orderList != null && !orderList.isEmpty()) {
                    String finalCompanyCode = companyCode;
                    String finalPlantId = plantId;
                    String finalLanguageId = languageId;
                    String finalWarehouseId = warehouseId;
                    orderList.stream().forEach(n -> {
                        try {
                            partialDeliveryConfirmationV3(finalCompanyCode, finalPlantId, finalLanguageId,
                                    finalWarehouseId, n.getPreOutboundNo(), n.getRefDocNumber(), loginUserId);
                        } catch (Exception e) {
                            throw new BadRequestException("Exception while Delivery Confirmation : " + e);
                        }
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("Exception deliveryConfirmation!");
            String finalCompanyCode = companyCode;
            String finalPlantId = plantId;
            String finalLanguageId = languageId;
            String finalWarehouseId = warehouseId;
            deliveryConfirmationV3.getLines().stream().forEach(n -> {
                pickupLineService.rollbackInventory(finalCompanyCode, finalPlantId, finalLanguageId, finalWarehouseId,
                        n.getOutbound());
                outboundLineV2Repository.deliveryConfirmationFailureProc(finalCompanyCode, finalPlantId,
                        finalLanguageId, finalWarehouseId, n.getOutbound());
            });
            throw e;
        }
    }

    /**
     * Modified for SAP orders - 30/06/2025
     * Aakash vinayak
     *
     * @param deliveryConfirmationV3
     * @throws Exception
     */
    public void deliveryConfirmationV4(DeliveryConfirmationV3 deliveryConfirmationV3,
                                       List<IKeyValuePair> proposedBarcodeIds) throws Exception {
        String companyCode = deliveryConfirmationV3.getCompanyCodeId();
        String plantId = deliveryConfirmationV3.getPlantId();
        String languageId = deliveryConfirmationV3.getLanguageId();
        String warehouseId = deliveryConfirmationV3.getWarehouseId();
        String loginUserId = deliveryConfirmationV3.getLoginUserId() != null ? deliveryConfirmationV3.getLoginUserId() : WK;
        String refDocNumber = null;
        String preOutboundNo = null;
        List<FetchImpl> orderList = new ArrayList<>();

        try {
            List<DeliveryConfirmationLineV3> lines = deliveryConfirmationV3.getLines();
            List<DeliveryConfirmationLineV3> pickedBarcodeIdLines = new ArrayList<>();

            /*--------------------------------Inventory Updates---------------------------------------------------*/
            if (lines != null && !lines.isEmpty()) {

                // Validate Delivery confirmation Template
//                List<IKeyValuePair> proposedBarcodeIds = validateDeliveryConfirmationV3(lines);

                for (DeliveryConfirmationLineV3 deliveryLine : lines) {
                    log.info("------deliveryLine----------> :" + deliveryLine);
                    OutboundHeaderV2 outboundHeader = outboundHeaderService.getOutboundHeaderV3(deliveryLine.getOutbound());
                    companyCode = outboundHeader.getCompanyCodeId();
                    plantId = outboundHeader.getPlantId();
                    languageId = outboundHeader.getLanguageId();
                    warehouseId = outboundHeader.getWarehouseId();
                    refDocNumber = outboundHeader.getRefDocNumber();
                    preOutboundNo = outboundHeader.getPreOutboundNo();
                    String customerId = outboundHeader.getCustomerId();
                    String barcodeId = deliveryLine.getHuSerialNo();
                    String itemCode = deliveryLine.getSkuCode();
                    double PICK_QTY = deliveryLine.getPickedQty() != null ? deliveryLine.getPickedQty() : 0;

                    boolean pass = proposedBarcodeIds.stream()
                            .anyMatch(n -> n.getItemCode().equalsIgnoreCase(deliveryLine.getSkuCode())
                                    && n.getBarcodeId().equalsIgnoreCase(deliveryLine.getHuSerialNo()));
                    log.info("ProposedBarcodeId: " + pass);

                    if (pass) {
                        createPickupLineForProposedPickupHeaderV2(companyCode, plantId, languageId, warehouseId,
                                refDocNumber, preOutboundNo, customerId, barcodeId, itemCode, PICK_QTY, loginUserId);
                    } else {
                        pickedBarcodeIdLines.add(deliveryLine);
                    }
                    FetchImpl fetch = new FetchImpl();
                    fetch.setRefDocNumber(refDocNumber);
                    fetch.setPreOutboundNo(preOutboundNo);
                    orderList.add(fetch);
                }

                log.info("PickedBarcodeIds: " + pickedBarcodeIdLines);
                if (pickedBarcodeIdLines != null && !pickedBarcodeIdLines.isEmpty()) {
                    for (DeliveryConfirmationLineV3 deliveryLine : pickedBarcodeIdLines) {
                        OutboundHeaderV2 outboundHeader = outboundHeaderService
                                .getOutboundHeaderV3(deliveryLine.getOutbound());
                        companyCode = outboundHeader.getCompanyCodeId();
                        plantId = outboundHeader.getPlantId();
                        languageId = outboundHeader.getLanguageId();
                        warehouseId = outboundHeader.getWarehouseId();
                        refDocNumber = outboundHeader.getRefDocNumber();
                        preOutboundNo = outboundHeader.getPreOutboundNo();
                        String customerId = outboundHeader.getCustomerId();
                        String barcodeId = deliveryLine.getHuSerialNo();
                        String itemCode = deliveryLine.getSkuCode();
                        double PICK_QTY = deliveryLine.getPickedQty() != null ? deliveryLine.getPickedQty() : 0;
                        createPickupLineForPickedBarcodeIdV2(companyCode, plantId, languageId, warehouseId, refDocNumber,
                                preOutboundNo, customerId, barcodeId, itemCode, PICK_QTY, loginUserId);
                    }
                }

                if (orderList != null && !orderList.isEmpty()) {
                    String finalCompanyCode = companyCode;
                    String finalPlantId = plantId;
                    String finalLanguageId = languageId;
                    String finalWarehouseId = warehouseId;
                    orderList.stream().forEach(n -> {
                        try {
                            partialDeliveryConfirmationV4(finalCompanyCode, finalPlantId, finalLanguageId,
                                    finalWarehouseId, n.getPreOutboundNo(), n.getRefDocNumber(), loginUserId);
                        } catch (Exception e) {
                            throw new BadRequestException("Exception while Delivery Confirmation : " + e);
                        }
                    });
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("Exception deliveryConfirmation!");
            String finalCompanyCode = companyCode;
            String finalPlantId = plantId;
            String finalLanguageId = languageId;
            String finalWarehouseId = warehouseId;
            deliveryConfirmationV3.getLines().stream().forEach(n -> {
                pickupLineService.rollbackInventory(finalCompanyCode, finalPlantId, finalLanguageId, finalWarehouseId,
                        n.getOutbound());
                outboundLineV2Repository.deliveryConfirmationFailureProc(finalCompanyCode, finalPlantId,
                        finalLanguageId, finalWarehouseId, n.getOutbound());
            });
            throw e;
        }
    }

    /**
     * @param lines
     */
    public List<IKeyValuePair> validateDeliveryConfirmationV3(List<DeliveryConfirmationLineV3> lines) {
        log.info("Delivery confirmation - Validation Initiated..!");
        List<String> validateItemCode = new ArrayList<>();
        List<String> validateDeliveryStatus = new ArrayList<>();
        List<IKeyValuePair> proposedBarcodeIds = new ArrayList<>();

        // Validation to check ItemCode present in respective order; throw exception
        // when ItemCode is not present
        lines.stream().forEach(n -> {
//            log.info(n.getSkuCode() + "|" + n.getOutbound());
            List<String> isItemCodePresent = outboundLineV2Repository.validateItemCode(n.getSkuCode(), n.getOutbound());
            log.info("isItemCodePresent: " + isItemCodePresent);
            List<String> isStatusDelivered = outboundLineV2Repository.validateDeliveryStatus(n.getHuSerialNo(),
                    n.getOutbound(), 59L);
            IKeyValuePair isProposedPickupHeader = outboundLineV2Repository
                    .validateItemCodeProposedBarcode(n.getHuSerialNo(), n.getOutbound(), n.getSkuCode());
            if (isItemCodePresent == null || isItemCodePresent.isEmpty()) {
                validateItemCode.add(n.getSkuCode());
            }
            if (isStatusDelivered != null && !isStatusDelivered.isEmpty()) {
                validateDeliveryStatus.add(n.getHuSerialNo());
            }
            if (isProposedPickupHeader != null) {
                proposedBarcodeIds.add(isProposedPickupHeader);
            }
        });

        log.info("Validate DeliveryStatus : " + validateDeliveryStatus);
        if (validateDeliveryStatus.size() > 0) {
//            throw new BadRequestException("Following HU Serial No already Delivery confirmed ---> " + validateDeliveryStatus);
            log.error("Following HU Serial No already Delivery confirmed ---> " + validateDeliveryStatus);
        }

        log.info("Validate ItemCode : " + validateItemCode);
        if (validateItemCode.size() > 0) {
//            throw new BadRequestException("Following ItemCodes not present in the Order Mentioned in Template ---> " + validateItemCode);
            log.error("Following ItemCodes not present in the Order Mentioned in Template ---> " + validateItemCode);
        }

        List<String> barcodeIds = lines.stream().filter(n -> n.getHuSerialNo() != null)
                .map(DeliveryConfirmationLineV3::getHuSerialNo).collect(Collectors.toList());
        List<String> isBarcodeExist = inventoryV2Repository.findBarcodeIdIn(barcodeIds);
        log.info("BarcodeId Validation : " + isBarcodeExist);
        if (isBarcodeExist.size() == 0) {
//            throw new BadRequestException("Following HU Serial No not present in Inventory Itself ---> " + isBarcodeExist);
            log.error("Following HU Serial No not present in Inventory Itself ---> " + isBarcodeExist);
        }
        log.info("proposedBarcodePresent : " + proposedBarcodeIds.size());
        return proposedBarcodeIds;
    }

    /**
     * @param lines
     * @return
     */
    public DeliveryConfirmationImplV3 deliveryConfirmationValidationV3(List<DeliveryConfirmationLineV3> lines) {
        log.info("Delivery confirmation - Validation Initiated..!");
        List<String> validateItemCode = new ArrayList<>();
        List<Long> invalidItemCode = new ArrayList<>();
        List<String> validateDeliveryStatus = new ArrayList<>();
        List<Long> invalidDeliveryStatus = new ArrayList<>();
        List<String> pickedHUSerial = new ArrayList<>();
        List<Long> invalidHUSerial = new ArrayList<>();
        List<IKeyValuePair> proposedBarcodeIds = new ArrayList<>();
        DeliveryConfirmationImplV3 deliveryConfirmationImpl = new DeliveryConfirmationImplV3();
        List<DeliveryConfirmationLineV3> filteredLines = new ArrayList<>();

        // Validation to check ItemCode present in respective order; throw exception
        // when ItemCode is not present
        lines.stream().forEach(n -> {
//            log.info(n.getSkuCode() + "|" + n.getOutbound());
            List<String> isItemCodePresent = outboundLineV2Repository.validateItemCode(n.getSkuCode(), n.getOutbound());
            log.info("isItemCodePresent: " + isItemCodePresent);
            List<String> isStatusDelivered = outboundLineV2Repository.validateDeliveryStatus(n.getHuSerialNo(),
                    n.getOutbound(), 59L);
            IKeyValuePair isProposedPickupHeader = outboundLineV2Repository
                    .validateItemCodeProposedBarcode(n.getHuSerialNo(), n.getOutbound(), n.getSkuCode());
            List<String> isBarcodeExist = inventoryV2Repository.findBarcodeId(n.getHuSerialNo(), n.getSkuCode());
            log.info("BarcodeId Validation : " + isBarcodeExist);
            if (isItemCodePresent == null || isItemCodePresent.isEmpty()) {
                validateItemCode.add(n.getSkuCode());
                invalidItemCode.add(n.getDeliveryId());
            }
            if (isStatusDelivered != null && !isStatusDelivered.isEmpty()) {
                validateDeliveryStatus.add(n.getHuSerialNo());
                invalidDeliveryStatus.add(n.getDeliveryId());
            }
            if (isBarcodeExist == null || isBarcodeExist.isEmpty()) {
                pickedHUSerial.add(n.getHuSerialNo());
                invalidHUSerial.add(n.getDeliveryId());
            }
            if (isProposedPickupHeader != null) {
                proposedBarcodeIds.add(isProposedPickupHeader);
            }
            if (validateItemCode.size() == 0 && validateDeliveryStatus.size() == 0 && pickedHUSerial.size() == 0) {
                filteredLines.add(n); // Item must present in order, picked barcode must present in inventory,
                // delivery status should not be 59
            }
        });

        log.info("Validate DeliveryStatus : " + validateDeliveryStatus);
        if (validateDeliveryStatus.size() > 0) {
//            throw new BadRequestException("Following HU Serial No already Delivery confirmed ---> " + validateDeliveryStatus);
            log.error("Following HU Serial No already Delivery confirmed ---> " + validateDeliveryStatus);
            deliveryConfirmationService.updateRemarks(invalidDeliveryStatus, FAILED_PROCESS_STATUS_ID,
                    "Duplicate Delivery Confirmation", new Date());
        }

        log.info("Validate ItemCode : " + validateItemCode);
        if (validateItemCode.size() > 0) {
//            throw new BadRequestException("Following ItemCodes not present in the Order Mentioned in Template ---> " + validateItemCode);
            log.error("Following ItemCodes not present in the Order Mentioned in Template ---> " + validateItemCode);
            deliveryConfirmationService.updateRemarks(invalidItemCode, FAILED_PROCESS_STATUS_ID, "Invalid ItemCode",
                    new Date());
        }

//        List<String> barcodeIds = lines.stream().filter(n -> n.getHuSerialNo() != null).map(DeliveryConfirmationLineV3::getHuSerialNo).collect(Collectors.toList());
//        List<String> isBarcodeExist = inventoryV2Repository.findBarcodeIdIn(barcodeIds);
//        log.info("BarcodeId Validation : " + isBarcodeExist);
        if (pickedHUSerial.size() > 0) {
//            throw new BadRequestException("Following HU Serial No not present in Inventory Itself ---> " + isBarcodeExist);
            log.error("Following HU Serial No not present in Inventory Itself ---> " + pickedHUSerial + "|"
                    + pickedHUSerial.size());
            deliveryConfirmationService.updateRemarks(invalidDeliveryStatus, FAILED_PROCESS_STATUS_ID,
                    "Invalid Hu Serial No for this ItemCode", new Date());
        }

        log.info("proposedBarcodePresent : " + proposedBarcodeIds.size());
        deliveryConfirmationImpl.setDeliveryConfirmationLines(filteredLines);
        deliveryConfirmationImpl.setProposedBarcodes(proposedBarcodeIds);
        log.info("deliveryConfirmationImpl : " + deliveryConfirmationImpl);
        return deliveryConfirmationImpl;
    }

    /**
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param customerId
     * @param barcodeId
     * @param itemCode
     */
    public void createPickupLineQualityHeaderLine(String companyCode, String plantId, String languageId, String warehouseId,
                                                  String refDocNumber, String preOutboundNo, String customerId, String barcodeId, String itemCode,
                                                  Double pickedQty, String loginUserId) throws Exception {
        try {
            log.info(companyCode + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + refDocNumber + "|" + preOutboundNo + "|" + customerId + "|" + barcodeId + "|" + itemCode);
            PickupHeaderV2 pickupHeader = pickupHeaderService.getPickupHeaderForPickUpLineV3(companyCode, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, customerId, barcodeId, itemCode);
            log.info("PickUpHeader : " + pickupHeader);
            String idMasterAuthToken = getIDMasterAuthToken();
            if (pickupHeader != null) {
                pickupLineService.createPickupLineNewV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, pickupHeader, pickedQty, loginUserId, idMasterAuthToken);
            } else {
                List<PickupHeaderV2> pickupHeaders = pickupHeaderService.getPickupHeaderByItemCodeV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, itemCode);
                log.info("PickupHeader List : " + pickupHeaders.size());
                if (pickupHeaders != null && !pickupHeaders.isEmpty()) {
                    for (PickupHeaderV2 dbPickUpHeader : pickupHeaders) {
                        if (dbPickUpHeader.getStatusId() != 59) {
                            pickupLineService.createPickupLineNewV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, dbPickUpHeader, 0D, loginUserId, idMasterAuthToken);
                        }
                    }
                    pickupLineService.createPickupLineNewV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, barcodeId, pickupHeaders.get(0), pickedQty, loginUserId, idMasterAuthToken);
                }
            }
        } catch (Exception e) {
            log.error("Exception while delivery Confirmation - pickup line confirm");
            outboundLineV2Repository.deliveryConfirmationFailureProc(companyCode, plantId, languageId, warehouseId, refDocNumber);
            throw e;
        }
    }

    /**
     * PickedBarcodeId
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param preOutboundNo
     * @param customerId
     * @param barcodeId
     * @param itemCode
     * @param pickedQty
     * @param loginUserId
     * @throws Exception
     */
    public void createPickupLineForPickedBarcodeId(String companyCode, String plantId, String languageId, String warehouseId,
                                                   String refDocNumber, String preOutboundNo, String customerId, String barcodeId, String itemCode,
                                                   Double pickedQty, String loginUserId) throws Exception {
        try {
            log.info(companyCode + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + refDocNumber + "|" + preOutboundNo + "|" + customerId + "|" + barcodeId + "|" + itemCode);
            String idMasterAuthToken = getIDMasterAuthToken();
            List<PickupHeaderV2> pickupHeaders = pickupHeaderService.getPickupHeaderByItemCodeV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, itemCode);
            log.info("PickupHeader List : " + pickupHeaders.size());
            if (pickupHeaders != null && !pickupHeaders.isEmpty()) {
                for (PickupHeaderV2 dbPickUpHeader : pickupHeaders) {
                    if (dbPickUpHeader.getStatusId() != 59) {
                        pickupLineService.createPickupLineNewV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, dbPickUpHeader, 0D, loginUserId, idMasterAuthToken);
                    }
                }
                pickupLineService.createPickupLineNewV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, barcodeId, pickupHeaders.get(0), pickedQty, loginUserId, idMasterAuthToken);
            }
        } catch (Exception e) {
            log.error("Exception while delivery Confirmation - pickup line confirm");
            outboundLineV2Repository.deliveryConfirmationFailureProc(companyCode, plantId, languageId, warehouseId, refDocNumber);
            throw e;
        }
    }

    /**
     * PickedBarcodeId
     * Modified for SAP orders - 30/06/2025
     * Aakash vinayak
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param preOutboundNo
     * @param customerId
     * @param barcodeId
     * @param itemCode
     * @param pickedQty
     * @param loginUserId
     * @throws Exception
     */
    public void createPickupLineForPickedBarcodeIdV2(String companyCode, String plantId, String languageId, String warehouseId,
                                                     String refDocNumber, String preOutboundNo, String customerId, String barcodeId, String itemCode,
                                                     Double pickedQty, String loginUserId) throws Exception {
        try {
            log.info(companyCode + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + refDocNumber + "|" + preOutboundNo + "|" + customerId + "|" + barcodeId + "|" + itemCode);
            String idMasterAuthToken = getIDMasterAuthToken();
            List<PickupHeaderV2> pickupHeaders = pickupHeaderService.getPickupHeaderByItemCodeV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, itemCode);
            log.info("PickupHeader List : " + pickupHeaders.size());
            if (pickupHeaders != null && !pickupHeaders.isEmpty()) {
                for (PickupHeaderV2 dbPickUpHeader : pickupHeaders) {
                    if (dbPickUpHeader.getStatusId() != 59) {
                        pickupLineService.createPickupLineNewV4(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, dbPickUpHeader, 0D, loginUserId, idMasterAuthToken);
                    }
                }
                pickupLineService.createPickupLineNewV4(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, barcodeId, pickupHeaders.get(0), pickedQty, loginUserId, idMasterAuthToken);
            }
        } catch (Exception e) {
            log.error("Exception while delivery Confirmation - pickup line confirm");
            outboundLineV2Repository.deliveryConfirmationFailureProc(companyCode, plantId, languageId, warehouseId, refDocNumber);
            throw e;
        }
    }

    /**
     * ProposedBarcodeId
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param preOutboundNo
     * @param customerId
     * @param barcodeId
     * @param itemCode
     * @param pickedQty
     * @param loginUserId
     * @throws Exception
     */
    public void createPickupLineForProposedPickupHeader(String companyCode, String plantId, String languageId, String warehouseId,
                                                        String refDocNumber, String preOutboundNo, String customerId, String barcodeId, String itemCode,
                                                        Double pickedQty, String loginUserId) throws Exception {
        try {
            log.info(companyCode + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + refDocNumber + "|" + preOutboundNo + "|" + customerId + "|" + barcodeId + "|" + itemCode);
            PickupHeaderV2 pickupHeader = pickupHeaderService.getPickupHeaderForPickUpLineV3(companyCode, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, customerId, barcodeId, itemCode);
            log.info("PickUpHeader : " + pickupHeader);
            String idMasterAuthToken = getIDMasterAuthToken();
            if (pickupHeader != null) {
                pickupLineService.createPickupLineNewV3(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, pickupHeader, pickedQty, loginUserId, idMasterAuthToken);
            }
        } catch (Exception e) {
            log.error("Exception while delivery Confirmation - pickup line confirm");
            outboundLineV2Repository.deliveryConfirmationFailureProc(companyCode, plantId, languageId, warehouseId, refDocNumber);
            throw e;
        }
    }

    /**
     * Modified for SAP orders - 30/06/2025
     * Aakash vinayak
     * <p>
     * ProposedBarcodeId
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param preOutboundNo
     * @param customerId
     * @param barcodeId
     * @param itemCode
     * @param pickedQty
     * @param loginUserId
     * @throws Exception
     */
    public void createPickupLineForProposedPickupHeaderV2(String companyCode, String plantId, String languageId, String warehouseId,
                                                          String refDocNumber, String preOutboundNo, String customerId, String barcodeId, String itemCode,
                                                          Double pickedQty, String loginUserId) throws Exception {
        try {
            log.info(companyCode + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + refDocNumber + "|" + preOutboundNo + "|" + customerId + "|" + barcodeId + "|" + itemCode);
            PickupHeaderV2 pickupHeader = pickupHeaderService.getPickupHeaderForPickUpLineV3(companyCode, plantId, languageId, warehouseId, preOutboundNo, refDocNumber, customerId, barcodeId, itemCode);
            log.info("PickUpHeader : " + pickupHeader);
            String idMasterAuthToken = getIDMasterAuthToken();
            if (pickupHeader != null) {
                pickupLineService.createPickupLineNewV4(companyCode, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, pickupHeader, pickedQty, loginUserId, idMasterAuthToken);
            }
        } catch (Exception e) {
            log.error("Exception while delivery Confirmation - pickup line confirm");
            outboundLineV2Repository.deliveryConfirmationFailureProc(companyCode, plantId, languageId, warehouseId, refDocNumber);
            throw e;
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param partnerCode
     * @param lineNumber
     * @param itemCode
     * @param manufacturerName
     * @param handlingEquipment
     * @param deliveryQty
     * @param deliveryOrderNo
     * @param statusId
     * @param statusDescription
     * @param loginUserId
     * @throws Exception
     */
    public void updateOutboundLineByQLCreateProc(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                 String preOutboundNo, String refDocNumber, String partnerCode, Long lineNumber,
                                                 String itemCode, String manufacturerName, String handlingEquipment, Double deliveryQty,
                                                 String deliveryOrderNo, Long statusId, String statusDescription, String loginUserId) throws Exception {
        try {
            outboundLineV2Repository.updateOutboundLineV3(companyCodeId, plantId, languageId, warehouseId,
                    preOutboundNo, refDocNumber, partnerCode, lineNumber,
                    itemCode, manufacturerName, handlingEquipment,
                    deliveryQty, deliveryOrderNo, statusId, statusDescription, loginUserId, new Date());
            log.info("------updateOutboundLine-------> : " + statusId + " updated...");
        } catch (Exception e) {
            log.error("OutboundLine Update while Quality Line create Exception : " + e.toString());
            throw e;
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param loginUserID
     * @throws Exception
     */
    public void deliveryConfirmationV3(String companyCodeId, String plantId, String languageId, String warehouseId,
                                       String preOutboundNo, String refDocNumber, String loginUserID) throws Exception {
        try {
            log.info("DeliveryConfirmation : " + companyCodeId + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + preOutboundNo + "|" + refDocNumber + "|" + loginUserID);
            /*--------------------OrderManagementLine-Check---------------------------------------------------------------------*/
            // OrderManagementLine checking for STATUS_ID - 42L, 43L
            boolean orderManagementLineCount = orderManagementLineService.getOrderManagementLineV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, Arrays.asList(42L, 43L));
            log.info("orderManagementLineCount ---- isConditionMet : " + orderManagementLineCount);
            if (orderManagementLineCount) {
                throw new BadRequestException("OrderManagementLine is not completely Processed.");
            }

            /*--------------------PickupHeader-Check---------------------------------------------------------------------*/
            // PickupHeader checking for STATUS_ID - 48
            boolean pickupHeaderCount = pickupHeaderService.getPickupHeaderCountForDeliveryConfirmationV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 48L);
            log.info("pickupHeaderCount ---- isConditionMet : " + pickupHeaderCount);
            if (pickupHeaderCount) {
                throw new BadRequestException("PickupHeader is not completely Processed.");
            }

            Long STATUS_ID_59 = 59L;
            statusDescription = getStatusDescription(STATUS_ID_59, languageId);
            outboundLineV2Repository.deliveryConfirmationProc(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription, loginUserID, new Date());

        } catch (Exception e) {
            log.error("Exception while delivery confirm : " + refDocNumber);
            e.printStackTrace();
        }
    }

    /**
     * Requested by Client(Partial Delivery Confirmation)
     *
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param loginUserID
     * @throws Exception
     */
    public void partialDeliveryConfirmationV3(String companyCodeId, String plantId, String languageId, String warehouseId,
                                              String preOutboundNo, String refDocNumber, String loginUserID) throws Exception {
        try {
            log.info("DeliveryConfirmation : " + companyCodeId + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + preOutboundNo + "|" + refDocNumber + "|" + loginUserID);
            /*--------------------OrderManagementLine-Check---------------------------------------------------------------------*/
            // OrderManagementLine checking for STATUS_ID - 42L, 43L
            List<Long> statusIds = Arrays.asList(42L, 43L);
            boolean orderManagementLineCount = orderManagementLineService.getOrderManagementLineV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, statusIds);
            log.info("orderManagementLineCount ---- isConditionMet : " + orderManagementLineCount);
            if (orderManagementLineCount) {
                log.info("Unallocation Initiated..!");
                unAllocateOrderManagementLine(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, statusIds, loginUserID);
            }

            /*--------------------PickupHeader-Check---------------------------------------------------------------------*/
            // PickupHeader checking for STATUS_ID - 48
            boolean pickupHeaderCount = pickupHeaderService.getPickupHeaderCountForDeliveryConfirmationV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 48L);
            log.info("pickupHeaderCount ---- isConditionMet : " + pickupHeaderCount);
            if (pickupHeaderCount) {
                log.info("PickupHeader is not completely Processed...!");
                unAllocateOrderManagementLineByPickupHeader(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 48L, loginUserID);
            }

            Long STATUS_ID_59 = 59L;
            statusDescription = getStatusDescription(STATUS_ID_59, languageId);
            outboundLineV2Repository.deliveryConfirmationProc(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription, loginUserID, new Date());
        } catch (Exception e) {
            log.error("Exception while delivery confirm : " + refDocNumber);
            e.printStackTrace();
        }
    }

    /**
     * Requested by Client(Partial Delivery Confirmation)
     * Modified for SAP orders - 30/06/2025
     * Aakash vinayak
     *
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param loginUserID
     * @throws Exception
     */
    public void partialDeliveryConfirmationV4(String companyCodeId, String plantId, String languageId, String warehouseId,
                                              String preOutboundNo, String refDocNumber, String loginUserID) throws Exception {
        try {
            log.info("DeliveryConfirmation : " + companyCodeId + "|" + plantId + "|" + languageId + "|" + warehouseId + "|" + preOutboundNo + "|" + refDocNumber + "|" + loginUserID);
            /*--------------------OrderManagementLine-Check---------------------------------------------------------------------*/
            // OrderManagementLine checking for STATUS_ID - 42L, 43L
            List<Long> statusIds = Arrays.asList(42L, 43L);
            boolean orderManagementLineCount = orderManagementLineService.getOrderManagementLineV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, statusIds);
            log.info("orderManagementLineCount ---- isConditionMet : " + orderManagementLineCount);
            if (orderManagementLineCount) {
                log.info("Unallocation Initiated..!");
                unAllocateOrderManagementLine(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, statusIds, loginUserID);
            }

            /*--------------------PickupHeader-Check---------------------------------------------------------------------*/
            // PickupHeader checking for STATUS_ID - 48
            boolean pickupHeaderCount = pickupHeaderService.getPickupHeaderCountForDeliveryConfirmationV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 48L);
            log.info("pickupHeaderCount ---- isConditionMet : " + pickupHeaderCount);
            if (pickupHeaderCount) {
                log.info("PickupHeader is not completely Processed...!");
                unAllocateOrderManagementLineByPickupHeader(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, 48L, loginUserID);
            }

            Long STATUS_ID_59 = 59L;
            statusDescription = getStatusDescription(STATUS_ID_59, languageId);
            outboundLineV2Repository.deliveryConfirmationProc(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, STATUS_ID_59, statusDescription, loginUserID, new Date());
        } catch (Exception e) {
            log.error("Exception while delivery confirm : " + refDocNumber);
            e.printStackTrace();
        }
    }


    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param statusIds
     * @param loginUserID
     */
    public void unAllocateOrderManagementLine(String companyCodeId, String plantId, String languageId, String warehouseId,
                                              String refDocNumber, String preOutboundNo, List<Long> statusIds, String loginUserID) throws Exception {
        try {
            List<OrderManagementLineV2> orderManagementLineList = orderManagementLineService.getOrderManagementLinesV3(
                    companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, statusIds);
            log.info("OrderManagementLine for UnAllocation : " + orderManagementLineList.size());
            if (orderManagementLineList != null && !orderManagementLineList.isEmpty()) {
                orderManagementLineList.stream().forEach(orderManagementLine -> {
                    unAllocateInventory(companyCodeId, plantId, languageId, warehouseId, orderManagementLine.getItemCode(),
                            orderManagementLine.getBarcodeId(), orderManagementLine.getManufacturerName(),
                            orderManagementLine.getProposedStorageBin(), orderManagementLine.getAllocatedQty());
                });
            }
        } catch (Exception e) {
            log.error("Exception while oml unallocation : " + e.getMessage());
            throw e;
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preOutboundNo
     * @param refDocNumber
     * @param statusId
     * @param loginUserID
     */
    public void unAllocateOrderManagementLineByPickupHeader(String companyCodeId, String plantId, String languageId, String warehouseId,
                                                            String refDocNumber, String preOutboundNo, Long statusId, String loginUserID) throws Exception {
        try {
            List<PickupHeaderV2> pickupHeaders = pickupHeaderService.getPickupHeaderForDeliveryConfirmationV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, preOutboundNo, statusId);
            if (pickupHeaders != null && !pickupHeaders.isEmpty()) {
                pickupHeaders.stream().forEach(dbPickupHeader -> {
                    unAllocateInventory(companyCodeId, plantId, languageId, warehouseId, dbPickupHeader.getItemCode(),
                            dbPickupHeader.getBarcodeId(), dbPickupHeader.getManufacturerName(),
                            dbPickupHeader.getProposedStorageBin(), dbPickupHeader.getPickToQty());
                });
            }
        } catch (Exception e) {
            log.error("Exception while oml unallocation : " + e.getMessage());
            throw e;
        }
    }

    /**
     * @param outboundReversalInputList
     * @param loginUserID
     * @return
     * @throws Exception
     */
    public List<OutboundReversalV2> batchOutboundReversalV3(List<InboundReversalInput> outboundReversalInputList, String loginUserID) throws Exception {
        log.info("OutboundReversal Input: " + outboundReversalInputList);
        if (outboundReversalInputList != null && !outboundReversalInputList.isEmpty()) {
            for (InboundReversalInput outboundReversalInput : outboundReversalInputList) {
                outboundReversalOml(outboundReversalInput.getCompanyCodeId(), outboundReversalInput.getPlantId(), outboundReversalInput.getLanguageId(),
                        outboundReversalInput.getWarehouseId(), outboundReversalInput.getRefDocNumber(), outboundReversalInput.getItemCode(), outboundReversalInput.getLineNumber(), loginUserID);
            }
        }
        return null;
    }

    /**
     * through Portal
     *
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param itemCode
     * @param loginUserID
     * @throws Exception
     */
    public void outboundReversalOml(String companyCodeId, String plantId, String languageId, String warehouseId,
                                    String refDocNumber, String itemCode, Long lineNumber, String loginUserID) throws Exception {
        try {
            statusDescription = getStatusDescription(22L, languageId);
            List<PickupLineV2> pickupLines = pickupLineService.getPickupLineForReversalV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, itemCode, lineNumber);
            log.info("PickupLine--------for reversal-------> : " + pickupLines.size());
            if (pickupLines != null && !pickupLines.isEmpty()) {
                for (PickupLineV2 pickupLine : pickupLines) {
                    InventoryV2 inventory = inventoryService.getOutboundReversalInventoryV3(companyCodeId, plantId, languageId, warehouseId,
                            pickupLine.getItemCode(), pickupLine.getManufacturerName(), pickupLine.getBarcodeId(), pickupLine.getPickedStorageBin());
                    log.info("Reversal Inventory : " + inventory);
                    if (inventory != null) {
                        double[] inventoryQty = inventoryUnAllocate(pickupLine.getPickConfirmQty(), inventory.getInventoryQuantity(), inventory.getAllocatedQuantity());
                        if (inventoryQty != null && inventoryQty.length > 2) {
                            inventory.setInventoryQuantity(inventoryQty[0]);
                            inventory.setAllocatedQuantity(inventoryQty[1]);
                            inventory.setReferenceField4(inventoryQty[2]);
                        }
                        InventoryV2 inventoryV2 = new InventoryV2();
                        BeanUtils.copyProperties(inventory, inventoryV2, CommonUtils.getNullPropertyNames(inventory));
                        inventoryV2 = inventoryV2Repository.save(inventoryV2);
                        log.info("-----1.Reversal InventoryV2 created-------: " + inventoryV2);
                    }
                    outboundLineV2Repository.outboundReversalStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber,
                            pickupLine.getBarcodeId(), 22L, statusDescription, loginUserID, new Date());
                }
            } else {
                List<OrderManagementLineV2> orderManagementLines = orderManagementLineService.getOrderManagementLinesV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, itemCode, lineNumber);
                log.info("OrderManagementLine----for reversal-----> : " + orderManagementLines);
                if (orderManagementLines != null && !orderManagementLines.isEmpty()) {
                    for (OrderManagementLineV2 orderManagementLine : orderManagementLines) {

                        InventoryV2 inventory = inventoryService.getOutboundInventoryV3(companyCodeId, plantId, languageId, warehouseId,
                                orderManagementLine.getItemCode(), orderManagementLine.getManufacturerName(), orderManagementLine.getBarcodeId(), orderManagementLine.getProposedStorageBin());
                        log.info("Reversal Inventory : " + inventory);
                        if (inventory != null) {
                            double[] inventoryQty = calculateInventoryUnAllocate(orderManagementLine.getAllocatedQty(), inventory.getInventoryQuantity(), inventory.getAllocatedQuantity());
                            if (inventoryQty != null && inventoryQty.length > 2) {
                                inventory.setInventoryQuantity(inventoryQty[0]);
                                inventory.setAllocatedQuantity(inventoryQty[1]);
                                inventory.setReferenceField4(inventoryQty[2]);
                            }
                            InventoryV2 inventoryV2 = new InventoryV2();
                            BeanUtils.copyProperties(inventory, inventoryV2, CommonUtils.getNullPropertyNames(inventory));
                            inventoryV2 = inventoryV2Repository.save(inventoryV2);
                            log.info("-----1.Reversal InventoryV2 created-------: " + inventoryV2);
                        }
                        outboundLineV2Repository.outboundReversalStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber,
                                orderManagementLine.getBarcodeId(), 22L, statusDescription, loginUserID, new Date());
                    }
                }
            }

            //Header statusCheck
            Long headerStatusUpdateCheck = preOutboundHeaderV2Repository.checkReversalHeaderStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber, 22L);
            log.info("headerStatusUpdateCheck : " + headerStatusUpdateCheck);
            if (headerStatusUpdateCheck == 1) {
                outboundLineV2Repository.outboundReversalHeaderStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber, 22L, statusDescription, loginUserID, new Date());
            }
            log.info("Outbound reversal finished !");
        } catch (Exception e) {
            log.error("Exception while outbound reversal process : " + e.getMessage());
            throw e;
        }
    }

    /**
     * throughUploadTemplate
     *
     * @param reversal
     * @throws Exception
     */
    public void batchOuboundReversalV3(ReversalV3 reversal) throws Exception {
        log.info("PutAway Reversal Input: " + reversal);
        if (reversal != null && reversal.getLines() != null && !reversal.getLines().isEmpty()) {
            for (ReversalLineV3 inboundReversalInput : reversal.getLines()) {
                outboundReversalV3(
                        reversal.getCompanyCodeId(), reversal.getPlantId(), reversal.getLanguageId(), reversal.getWarehouseId(),
                        inboundReversalInput.getOrderNumber(), inboundReversalInput.getHuSerialNo(), reversal.getLoginUserId());
            }
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param barcodeId
     * @param loginUserID
     * @throws Exception
     */
    public void outboundReversalV3(String companyCodeId, String plantId, String languageId, String warehouseId,
                                   String refDocNumber, String barcodeId, String loginUserID) throws Exception {
        try {
            PickupLineV2 pickupLine = pickupLineService.getPickupLineForReversalV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, barcodeId);
            log.info("PickupLine--------for reversal-------> : " + pickupLine);
            if (pickupLine != null) {
                InventoryV2 inventory = inventoryService.getOutboundReversalInventoryV3(companyCodeId, plantId, languageId, warehouseId,
                        pickupLine.getItemCode(), pickupLine.getManufacturerName(), barcodeId, pickupLine.getPickedStorageBin());
                log.info("Reversal Inventory : " + inventory);
                if (inventory != null) {
                    double[] inventoryQty = inventoryUnAllocate(pickupLine.getPickConfirmQty(), inventory.getInventoryQuantity(), inventory.getAllocatedQuantity());
                    if (inventoryQty != null && inventoryQty.length > 2) {
                        inventory.setInventoryQuantity(inventoryQty[0]);
                        inventory.setAllocatedQuantity(inventoryQty[1]);
                        inventory.setReferenceField4(inventoryQty[2]);
                    }
                    InventoryV2 inventoryV2 = new InventoryV2();
                    BeanUtils.copyProperties(inventory, inventoryV2, CommonUtils.getNullPropertyNames(inventory));
                    inventoryV2 = inventoryV2Repository.save(inventoryV2);
                    log.info("-----1.Reversal InventoryV2 created-------: " + inventoryV2);
                }
            }
//            else {
//                OrderManagementLineV2 orderManagementLine = orderManagementLineService.getOrderManagementLineV3(companyCodeId, plantId, languageId, warehouseId, refDocNumber, barcodeId);
//                log.info("OrderManagementLine----for reversal-----> : " + orderManagementLine);
//                if(orderManagementLine != null) {
//                    InventoryV2 inventory = inventoryService.getOutboundInventoryV3(companyCodeId, plantId, languageId, warehouseId,
//                            orderManagementLine.getItemCode(), orderManagementLine.getManufacturerName(), barcodeId, orderManagementLine.getProposedStorageBin());
//                    log.info("Reversal Inventory : " + inventory);
//                    if(inventory != null) {
//                        double[] inventoryQty = calculateInventoryUnAllocate(orderManagementLine.getAllocatedQty(), inventory.getInventoryQuantity(), inventory.getAllocatedQuantity());
//                        if (inventoryQty != null && inventoryQty.length > 2) {
//                            inventory.setInventoryQuantity(inventoryQty[0]);
//                            inventory.setAllocatedQuantity(inventoryQty[1]);
//                            inventory.setReferenceField4(inventoryQty[2]);
//                        }
//                        InventoryV2 inventoryV2 = new InventoryV2();
//                        BeanUtils.copyProperties(inventory, inventoryV2, CommonUtils.getNullPropertyNames(inventory));
//                        inventoryV2 = inventoryV2Repository.save(inventoryV2);
//                        log.info("-----1.Reversal InventoryV2 created-------: " + inventoryV2);
//                    }
//                }
//            }
            statusDescription = getStatusDescription(22L, languageId);
            outboundLineV2Repository.outboundReversalStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber, barcodeId, 22L, statusDescription, loginUserID, new Date());

            //Header statusCheck
            Long headerStatusUpdateCheck = preOutboundHeaderV2Repository.checkReversalHeaderStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber, 22L);
            log.info("headerStatusUpdateCheck : " + headerStatusUpdateCheck);
            if (headerStatusUpdateCheck == 1) {
                outboundLineV2Repository.outboundReversalHeaderStatusUpdate(companyCodeId, plantId, languageId, warehouseId, refDocNumber, 22L, statusDescription, loginUserID, new Date());
            }
            log.info("Outbound reversal finished !");
        } catch (Exception e) {
            log.error("Exception while outbound reversal process : " + e.getMessage());
            throw e;
        }
    }

    /**
     * @param companyCodeId
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param itemCode
     * @param barcodeId
     * @param manufacturerName
     * @param storageBin
     */
    @Transactional
    public void unAllocateInventory(String companyCodeId, String plantId, String languageId, String warehouseId,
                                    String itemCode, String barcodeId, String manufacturerName, String storageBin, Double allocatedQty) {
        InventoryV2 inventory = inventoryService.getInventoryForPickUpLineV3(companyCodeId, plantId, languageId, warehouseId, itemCode, manufacturerName, barcodeId, storageBin);
        log.info("DLV CNF Inventory record queried: " + inventory);
        if (inventory != null) {
            try {
                double[] inventoryQty = calculateInventoryUnAllocate(allocatedQty, inventory.getInventoryQuantity(), inventory.getAllocatedQuantity());
                if (inventoryQty != null && inventoryQty.length > 2) {
                    inventory.setInventoryQuantity(inventoryQty[0]);
                    inventory.setAllocatedQuantity(inventoryQty[1]);
                    inventory.setReferenceField4(inventoryQty[2]);
                }

                InventoryV2 inventoryV2 = new InventoryV2();
                BeanUtils.copyProperties(inventory, inventoryV2, CommonUtils.getNullPropertyNames(inventory));
                inventoryV2.setUpdatedOn(new Date());

                try {
                    inventoryV2 = inventoryV2Repository.save(inventoryV2);
                    log.info("-----Inventory2 updated-------: " + inventoryV2);
                } catch (Exception e1) {
                    log.error("--ERROR--schedulePostPickupLineProcessV2 ----level1--inventory--error----> :" + e1.toString());
                    e1.printStackTrace();

                    // Inventory Error Handling
                    InventoryTrans newInventoryTrans = new InventoryTrans();
                    BeanUtils.copyProperties(inventory, newInventoryTrans, CommonUtils.getNullPropertyNames(inventory));
                    newInventoryTrans.setReRun(0L);
                    InventoryTrans inventoryTransCreated = inventoryTransRepository.save(newInventoryTrans);
                    log.error("inventoryTransCreated -------- :" + inventoryTransCreated);
                }
            } catch (Exception e) {
                log.error("Inventory Update :" + e.toString());
                e.printStackTrace();
            }
        }
    }

    /**
     *
     */
//	@Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT2M")
//	private void updateErroredOutInventory () {
//		List<InventoryTrans> inventoryTransList = inventoryTransRepository.findByReRun(0L);
//		inventoryTransList.stream().forEach( it -> {
//			log.info("----updateErroredOutInventory-->: " + it);
//			inventoryV2Repository.updateInventory(it.getWarehouseId(),
//					it.getPackBarcodes(), it.getItemCode(),
//					it.getStorageBin(), it.getInventoryQuantity(), it.getAllocatedQuantity());
//			it.setReRun(1L);
//			inventoryTransRepository.save(it);
//			log.info("----updateInventoryTrans-is-done-->: " + it);
//		});
//	}

    //========================PGIReversal========================================================

    /**
     * Preoutbound header/line, order mgt header/line, pickup header/line, outboundheader/line, quality header/line
     *
     * @param dcReversalRequestList
     * @throws Exception
     */
    public List<DCReversalRequest> doPGIReversalV3(List<DCReversalRequest> dcReversalRequestList) throws Exception {
        final String REVERSED = "REVERSED";

        log.info("dcReversalRequestList -----> {}", dcReversalRequestList);

        try {
            for (DCReversalRequest dcReversalRequest : dcReversalRequestList) {

                if (dcReversalRequest.getRefDocNo() == null) {
                    throw new BadRequestException("Atleast Provide RefDocNo to Continue Reversal Process");
                }

                // PreOutboundHeader
                preOutboundHeaderV2Repository.updatePreOutboundHeaderStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), 1L, REVERSED);
                log.info("----updatePreOutboundHeaderStatusV3----->: ");

                preOutboundLineV2Repository.updatePreOutboundLineStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), dcReversalRequest.getItemCode(),
                        1L, REVERSED);
                log.info("----updatePreOutboundLineStatusV3----->: ");

                //----------------------------------------------
                outboundHeaderV2Repository.updateOutboundHeaderReversal(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(),
                        1L, REVERSED);
                log.info("----updateOutboundHeaderStatusV3----->: ");

                outboundLineV2Repository.updateOutboundLineStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), dcReversalRequest.getItemCode(),
                        1L, REVERSED);
                log.info("----updateOutboundLineStatusV3----->: ");

                //----------------------------------------------
                orderManagementHeaderV2Repository.updateOrderManagementHeaderStatusForReversalV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), 1L, REVERSED);
                log.info("----updateOrderManagementHeaderStatusForReversalV3----->: ");

                orderManagementLineV2Repository.updateOrderManagementLineStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), dcReversalRequest.getItemCode(),
                        1L, REVERSED);
                log.info("----updateOrderManagementLineStatusV3----->: ");

                //----------------------------------------------
                pickupHeaderV2Repository.updatePickupHeaderStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), dcReversalRequest.getItemCode(),
                        1L, REVERSED);
                log.info("----updatePickupHeaderForReversalV3----->: ");

                pickupLineV2Repository.updatePickupLineStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), dcReversalRequest.getItemCode(),
                        1L, REVERSED);
                log.info("----updatePickupLineStatusV3----->: ");

                //----------------------------------------------
                qualityHeaderV2Repository.updateQualityHeaderStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), 1L, REVERSED);
                log.info("----updateQualityHeaderStatusV3----->: ");

                qualityLineV2Repository.updateQualityLineStatusV3(COMPANY_CODE, dcReversalRequest.getPlantId(),
                        getLanguageId(), dcReversalRequest.getWarehouseId(), dcReversalRequest.getRefDocNo(), dcReversalRequest.getItemCode(),
                        1L, REVERSED);
                log.info("----updateQualityLineStatus----->: ");

                /**
                 * Inventory updation logic removed binclassId filter
                 * 16-12-2026
                 * Aakash Vinayak
                 */
                IInventoryImpl inventoryForReversal = inventoryV2Repository.findInventoryForReversal(COMPANY_CODE, getLanguageId(), dcReversalRequest.getPlantId(),
                        dcReversalRequest.getWarehouseId(), dcReversalRequest.getBarCodeId(), dcReversalRequest.getItemCode());

                log.info("inventoryForReversal ----> {}", inventoryForReversal);

                InventoryV2 inventoryV2 = new InventoryV2();
                BeanUtils.copyProperties(inventoryForReversal, inventoryV2, CommonUtils.getNullPropertyNames(inventoryForReversal));

                inventoryV2.setInventoryQuantity(1.0);
                inventoryV2.setReferenceField4(1.0);
                inventoryV2.setBarcodeId(inventoryForReversal.getBarcodeId());
                inventoryV2.setItemCode(inventoryForReversal.getItemCode());
                inventoryV2.setPackBarcodes(inventoryForReversal.getPackBarcodes());
                inventoryV2.setStorageBin(inventoryForReversal.getStorageBin());
                inventoryV2.setReferenceField3(inventoryForReversal.getReferenceField3());
                inventoryV2.setReferenceField9(inventoryForReversal.getReferenceField9());
                inventoryV2.setReferenceField10(inventoryForReversal.getReferenceField10());
                inventoryV2.setManufacturerCode(inventoryForReversal.getManufacturerCode());
                inventoryV2.setCompanyCodeId(inventoryForReversal.getCompanyCodeId());
                inventoryV2.setCompanyDescription(inventoryForReversal.getCompanyDescription());
                inventoryV2.setPlantId(inventoryForReversal.getPlantId());
                inventoryV2.setPlantDescription(inventoryForReversal.getPlantDescription());
                inventoryV2.setWarehouseId(inventoryForReversal.getWarehouseId());
                inventoryV2.setWarehouseDescription(inventoryForReversal.getWarehouseDescription());
                inventoryV2.setMaterialNo(inventoryForReversal.getMaterialNo());
                inventoryV2.setPriceSegment(inventoryForReversal.getPriceSegment());
                inventoryV2.setArticleNo(inventoryForReversal.getArticleNo());
                inventoryV2.setGender(inventoryForReversal.getGender());
                inventoryV2.setColor(inventoryForReversal.getColor());
                inventoryV2.setSize(inventoryForReversal.getSize());
                inventoryV2.setNoPairs(inventoryForReversal.getNoPairs());
                inventoryV2.setStatusDescription(inventoryForReversal.getStatusDescription());
                inventoryV2.setItemTypeDescription(inventoryForReversal.getItemTypeDescription());
                inventoryV2.setManufacturerName(inventoryForReversal.getManufacturerName());
                inventoryV2.setVariantCode(inventoryForReversal.getVariantCode());
                inventoryV2.setVariantSubCode(inventoryForReversal.getVariantSubCode());
                inventoryV2.setBatchSerialNumber(inventoryForReversal.getBatchSerialNumber());
                inventoryV2.setStockTypeId(inventoryForReversal.getStockTypeId());
                inventoryV2.setSpecialStockIndicatorId(inventoryForReversal.getSpecialStockIndicatorId());
                inventoryV2.setStorageMethod(inventoryForReversal.getStorageMethod());
                inventoryV2.setBinClassId(inventoryForReversal.getBinClassId());

                inventoryV2.setCreatedBy("ADMIN");
                inventoryV2.setCreatedOn(new Date());

                inventoryV2Repository.save(inventoryV2);
                log.info("inventoryV2 saved ----> {}", inventoryV2);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new BadRequestException("dc Reversal error");
        }

        return dcReversalRequestList;
    }


    /**
     *
     *
     *
     * @param deliveryConfirmationV3
     * @throws Exception
     */
    public void createPickupHeaderProcess(DeliveryConfirmationV3 deliveryConfirmationV3) throws Exception {
        try {
            List<DeliveryConfirmationLineV3> deliveryLines = deliveryConfirmationV3.getLines();
            if (deliveryLines != null && !deliveryLines.isEmpty()) {

                for (DeliveryConfirmationLineV3 deliveryLine : deliveryLines) {
                    OutboundHeaderV2 outHeader = outboundHeaderV2Repository.findTopByRefDocNumberAndDeletionIndicatorOrderByCreatedOnDesc(deliveryLine.getOutbound(), 0L);
                    String customerId = outHeader.getCustomerId();
                    String barcodeId = deliveryLine.getHuSerialNo();
                    String itemCode = deliveryLine.getSkuCode();
                    String companyCodeId = outHeader.getCompanyCodeId();
                    String plantId = outHeader.getPlantId();
                    String warehouseId = outHeader.getWarehouseId();
                    String languageId = outHeader.getLanguageId();
                    String loginUserId = deliveryConfirmationV3.getLoginUserId() != null ? deliveryConfirmationV3.getLoginUserId() : WK;
                    double pickedQty = deliveryLine.getPickedQty() != null ? deliveryLine.getPickedQty() : 0;

                    log.info("Get PickupHeader Values -----> Company {}, PlantId {}, WarehouseId {}, LanguageId {}, PreOutboundNo {}, RefDocNo {}, CustomerId {}, BarcodeId {}, ItemCode {}  ",
                            outHeader.getCompanyCodeId(), outHeader.getPlantId(), outHeader.getWarehouseId(), outHeader.getLanguageId(), outHeader.getPreOutboundNo(), outHeader.getRefDocNumber(), customerId, barcodeId, itemCode );

                    PickupHeaderV2 pickupHeader = pickupHeaderService.getPickupHeaderForPickUpLineV3(outHeader.getCompanyCodeId(), outHeader.getPlantId(), outHeader.getLanguageId(),
                            outHeader.getWarehouseId(), outHeader.getPreOutboundNo(), outHeader.getRefDocNumber(), customerId, barcodeId, itemCode);
                    log.info("PickUpHeader Values in DeliveryConfirm : " + pickupHeader);
                    String idMasterAuthToken = getIDMasterAuthToken();
                    if (pickupHeader != null) {
                        log.info("Same BarcodeId in DeliveryConfirmation ----------------------------------->");
                        pickupLineService.createPickupLineInDeliveryConfirmation(outHeader.getCompanyCodeId(), outHeader.getPlantId(), outHeader.getLanguageId(), outHeader.getWarehouseId(),
                                outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), pickupHeader, pickedQty, loginUserId, idMasterAuthToken);
                    } else {
                        log.info("Different BarcodeId in DeliveryConfirmation ------------------------------> STEP 1");
                        List<PickupHeaderV2> pickupHeaders = pickupHeaderService.getPickupHeaderByItemCodeV3(outHeader.getCompanyCodeId(), outHeader.getPlantId(), outHeader.getLanguageId(), outHeader.getWarehouseId(),
                                outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), itemCode);

                        log.info("PickupHeader Size is {} DeliveryConfirmation --------------------------------->STEP 2", pickupHeaders.size());
                        if(!pickupHeaders.isEmpty()) {
                            log.info("PickupLine Creation Logic Started ---------------->");
                            pickupLineService.createPickupLineNewV4(outHeader.getCompanyCodeId(), outHeader.getPlantId(), outHeader.getLanguageId(), outHeader.getWarehouseId(),
                                    outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), barcodeId, pickupHeaders.get(0), pickedQty, loginUserId, idMasterAuthToken);
                        } else {
                            log.info("PickupHeader Values is Empty --------> Inventory Allocation Started this Order No " + outHeader.getRefDocNumber());
                            pickupLineService.updateInventoryPickedBarcodeV3(companyCodeId, plantId, languageId, warehouseId,
                                    itemCode, "WK", barcodeId, null, pickedQty, loginUserId);

                            Long STATUS_ID = 59L;
                            statusDescription = stagingLineV2Repository.getStatusDescription(STATUS_ID, languageId);
                            outboundLineV2Repository.updateOutboundLineForDeliveryConfirm(companyCodeId, plantId, languageId, warehouseId, outHeader.getPreOutboundNo(),
                                    outHeader.getRefDocNumber(), outHeader.getPartnerCode(), itemCode, "WK", pickedQty, STATUS_ID, statusDescription, loginUserId, new Date());
                            log.info("OutboundLine Status Updated Successfully -----------> RefDocNo Is ---> " + outHeader.getRefDocNumber());

                            outboundLineV2Repository.deliveryConfirmationProc(companyCodeId, plantId, languageId, warehouseId,
                                    outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), STATUS_ID, statusDescription, loginUserId, new Date());

                            log.info("Outbound Order Status Updated Successfully --------------------> RefDocNo Is ---> " + outHeader.getRefDocNumber());
                        }

                    }
                }
            }
        } catch (Exception e) {
            log.error("Exception validation deliveryConfirmation! " + e.getMessage());
            throw e;
        }
    }

    /**
     *
     * @param deliveryConfirmationList deliveryConfirmationList
     */
    public void updateInventory(List<DeliveryConfirmation> deliveryConfirmationList) {
        try {
            for (DeliveryConfirmation outboundHeader : deliveryConfirmationList) {
                try {
                    OutboundHeaderV2 outHeader = outboundHeaderV2Repository.findTopByRefDocNumberAndDeletionIndicatorOrderByCreatedOnDesc(outboundHeader.getOutbound(), 0L);
                    String companyCodeId = outboundHeader.getCompanyCodeId();
                    String plantId = outboundHeader.getPlantId();
                    String warehouseId = outboundHeader.getWarehouseId();
                    String languageId = outboundHeader.getLanguageId();
                    String barcodeId = outboundHeader.getHuSerialNo();
                    String itemCode = outboundHeader.getSkuCode();
                    Double pickedQty = outboundHeader.getPickedQty();
                    String loginUserId = "WK";

                    log.info("PickupHeader Values is Empty --------> Inventory Allocation Started this Order No " + outboundHeader.getOutbound());
                    InventoryV2 inventoryV2 =  pickupLineService.updateInventoryInDeliveryConfirmation(companyCodeId, plantId, languageId, warehouseId,
                            itemCode, "WK", barcodeId,  pickedQty, loginUserId);

                    Long STATUS_ID = 59L;
                    statusDescription = stagingLineV2Repository.getStatusDescription(STATUS_ID, languageId);
                    outboundLineV2Repository.updateOutboundLineForDeliveryConfirm(companyCodeId, plantId, languageId, warehouseId, outHeader.getPreOutboundNo(),
                            outHeader.getRefDocNumber(), outHeader.getPartnerCode(), itemCode, "WK", pickedQty, STATUS_ID, statusDescription, loginUserId, new Date());
                    log.info("OutboundLine Status Updated Successfully -----------> RefDocNo Is ---> " + outHeader.getRefDocNumber());

//                    outboundLineV2Repository.deliveryConfirmationProc(companyCodeId, plantId, languageId, warehouseId,
//                            outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), STATUS_ID, statusDescription, loginUserId, new Date());
//                    log.info("Outbound Order Status Updated Successfully --------------------> RefDocNo Is ---> " + outHeader.getRefDocNumber());

                    try {
                        int headerStatus = outboundHeaderV2Repository.updateOutboundHeaderStatus(companyCodeId, plantId, languageId, warehouseId, outHeader.getRefDocNumber(), STATUS_ID, statusDescription);
                        log.info("Outbound Order Status Updated Successfully --------------------> Affected Row's---> " + headerStatus);

                        int preOutboundHeaderStatus = preOutboundHeaderV2Repository.updatePreOutboundHeaderStatusV2(companyCodeId, plantId, languageId, warehouseId, outHeader.getRefDocNumber(), STATUS_ID, statusDescription);
                        log.info("PreOutbound Order Status Updated Successfully -------------------->  Affected Row's ---> " + preOutboundHeaderStatus);

//                        if(DataBaseContextHolder.getCurrentDb().equalsIgnoreCase("CHN")) {
                            int orderManagementLine = orderManagementLineV2Repository.updateOrderManagementLineStatus(companyCodeId, plantId, languageId, warehouseId, barcodeId, STATUS_ID, statusDescription);
                            log.info("OrderManagementLine Order Status Updated Sucessfully ----------------->  Affected Row's ---> " + orderManagementLine);
//                        } else {
//                            int orderManagementLine = orderManagementLineV2Repository.updateOrderManagementLineStatusV3(companyCodeId, plantId, languageId, warehouseId, outHeader.getRefDocNumber(),
//                                    STATUS_ID, statusDescription);
//                            log.info("OrderManagementLine Order Status Updated Sucessfully ----------------->  Affected Row's ---> " + orderManagementLine);
//                        }
                    } catch (Exception e) {
                        log.info("Exception In DeliveryConfirm Status Id Update -->"+ e.getMessage());
                        outboundLineV2Repository.deliveryConfirmationProc(companyCodeId, plantId, languageId, warehouseId,
                            outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), STATUS_ID, statusDescription, loginUserId, new Date());
                    }

                    int leadTimeUpdate = pickupHeaderV2Repository.updateLeadTime(companyCodeId, plantId, languageId, warehouseId,
                            outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), new Date(), STATUS_ID, statusDescription);
                    log.info("Lead time update completed. RefDocNo: {}, PreOutboundNo: {}, Rows Updated: {}",
                            outHeader.getRefDocNumber(), outHeader.getPreOutboundNo(), leadTimeUpdate);

                    String storageBin = "0";
                    if(inventoryV2 != null && inventoryV2.getStorageBin() != null) {
                        storageBin = inventoryV2.getStorageBin();
                    }
                    log.info("StorageBin --> " + storageBin);
                    deliveryConfirmationRepository.updateProcessStatusId(outboundHeader.getDeliveryId(), 90L, new Date(), storageBin);
                    log.info("Delivery Confirmation Updated Successfully this Delivery Id --- > " + outboundHeader.getDeliveryId());

                } catch (Exception e) {
                    log.info("Exception Throw & Called Process Inventory Update ");
                    pickupLineService.updateInventoryInDeliveryConfirmation(outboundHeader.getCompanyCodeId(), outboundHeader.getPlantId(), outboundHeader.getLanguageId(), outboundHeader.getWarehouseId(),
                            outboundHeader.getSkuCode(), "WK", outboundHeader.getHuSerialNo(), outboundHeader.getPickedQty(), outboundHeader.getLoginUserId());
                    deliveryConfirmationRepository.updateProcessStatusIdDLV(outboundHeader.getDeliveryId(), 100L, new Date());
//                    if(DataBaseContextHolder.getCurrentDb().equalsIgnoreCase("CHN")) {
                        int orderManagementLine = orderManagementLineV2Repository.updateOrderManagementLineStatus(outboundHeader.getCompanyCodeId(), outboundHeader.getPlantId(), outboundHeader.getLanguageId(),
                                outboundHeader.getWarehouseId(), outboundHeader.getHuSerialNo() , 59L, statusDescription);
                        log.info("OrderManagementLine Order Status Updated Sucessfully ----------------->  Affected Row's ---> " + orderManagementLine);
//                    }
                }
            }
        } catch (Exception e) {
            throw new BadRequestException("Delivery Confirmation Error For RefDocNo --> " + deliveryConfirmationList.get(0).getOutbound());
        }
    }
}