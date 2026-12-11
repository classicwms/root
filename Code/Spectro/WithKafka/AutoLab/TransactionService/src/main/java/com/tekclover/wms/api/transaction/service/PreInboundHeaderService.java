package com.tekclover.wms.api.transaction.service;

import com.microsoft.sqlserver.jdbc.SQLServerException;
import com.tekclover.wms.api.transaction.model.IDescriptionProjection;
import com.tekclover.wms.api.transaction.model.errorlog.ErrorLog;

import com.tekclover.wms.api.transaction.controller.exception.BadRequestException;
import com.tekclover.wms.api.transaction.model.IKeyValuePair;
import com.tekclover.wms.api.transaction.model.auth.AuthToken;
import com.tekclover.wms.api.transaction.model.dto.*;
import com.tekclover.wms.api.transaction.model.inbound.InboundHeader;
import com.tekclover.wms.api.transaction.model.inbound.InboundLine;
import com.tekclover.wms.api.transaction.model.inbound.UpdateInboundHeader;
import com.tekclover.wms.api.transaction.model.inbound.gr.StorageBinPutAway;
import com.tekclover.wms.api.transaction.model.inbound.gr.v2.GrHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.inventory.v2.InventoryV2;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.*;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundHeaderEntityV2;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.PreInboundLineEntityV2;
import com.tekclover.wms.api.transaction.model.inbound.preinbound.v2.SearchPreInboundHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.putaway.v2.PutAwayLineV2;
import com.tekclover.wms.api.transaction.model.inbound.staging.StagingHeader;
import com.tekclover.wms.api.transaction.model.inbound.staging.v2.StagingHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.staging.v2.StagingLineEntityV2;
import com.tekclover.wms.api.transaction.model.inbound.v2.InboundHeaderV2;
import com.tekclover.wms.api.transaction.model.inbound.v2.InboundLineV2;
import com.tekclover.wms.api.transaction.model.trans.InventoryTrans;
import com.tekclover.wms.api.transaction.model.warehouse.inbound.v2.InboundOrderV2;
import com.tekclover.wms.api.transaction.repository.*;
import com.tekclover.wms.api.transaction.repository.specification.PreInboundHeaderSpecification;
import com.tekclover.wms.api.transaction.repository.specification.PreInboundHeaderV2Specification;
import com.tekclover.wms.api.transaction.util.CommonUtils;
import com.tekclover.wms.api.transaction.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.LockAcquisitionException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.lang.reflect.InvocationTargetException;
import java.sql.SQLException;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
public class PreInboundHeaderService extends BaseService {
    @Autowired
    private ImBasicData1V2Repository imBasicData1V2Repository;

    private static String WAREHOUSEID_NUMBERRANGE = "110";

//	@Autowired
//	MongoInboundRepository mongoRepository;

    @Autowired
    private PreInboundHeaderRepository preInboundHeaderRepository;

    @Autowired
    private PreInboundLineRepository preInboundLineRepository;

    @Autowired
    private InboundHeaderRepository inboundHeaderRepository;

    @Autowired
    private InboundLineRepository inboundLineRepository;

    @Autowired
    private StagingHeaderRepository stagingHeaderRepository;

    @Autowired
    private AuthTokenService authTokenService;

    @Autowired
    private IDMasterService idmasterService;

    @Autowired
    private MastersService mastersService;

    @Autowired
    private PreInboundLineService preInboundLineService;

    @Autowired
    private InboundHeaderService inboundHeaderService;

    @Autowired
    private InboundLineService inboundLineService;

    @Autowired
    InboundIntegrationLogRepository inboundIntegrationLogRepository;

    @Autowired
    OrderService orderService;

    //--------------------------------------------------------------------------------------------------------------
    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ImBasicData1Repository imBasicData1Repository;

    @Autowired
    private StagingLineService stagingLineService;

    @Autowired
    private StagingHeaderV2Repository stagingHeaderV2Repository;

    @Autowired
    private InboundOrderV2Repository inboundOrderV2Repository;

    @Autowired
    private PreInboundHeaderV2Repository preInboundHeaderV2Repository;

    @Autowired
    private PreInboundLineV2Repository preInboundLineV2Repository;

    @Autowired
    private StagingLineV2Repository stagingLineV2Repository;

    @Autowired
    private InboundHeaderV2Repository inboundHeaderV2Repository;

    @Autowired
    private InboundLineV2Repository inboundLineV2Repository;

    @Autowired
    private ErrorLogRepository exceptionLogRepo;

    @Autowired
    private GrHeaderV2Repository grHeaderV2Repository;

    String statusDescription = null;

    @Autowired
    PutAwayLineV2Repository putAwayLineV2Repository;

    @Autowired
    InventoryService inventoryService;

    @Autowired
    InventoryV2Repository inventoryV2Repository;
    //--------------------------------------------------------------------------------------------------------------

    /**
     * getPreInboundHeaders
     *
     * @return
     */
    public List<PreInboundHeader> getPreInboundHeaders() {
        List<PreInboundHeaderEntity> preInboundHeaderEntityList = preInboundHeaderRepository.findAll();
        preInboundHeaderEntityList = preInboundHeaderEntityList.stream()
                .filter(n -> n.getDeletionIndicator() != null && n.getDeletionIndicator() == 0)
                .collect(Collectors.toList());

        List<PreInboundHeader> headerList = new ArrayList<PreInboundHeader>();
        for (PreInboundHeaderEntity preInboundHeaderEntity : preInboundHeaderEntityList) {
            List<PreInboundLineEntity> lineEntityList = preInboundLineRepository.findByPreInboundNoAndDeletionIndicator(preInboundHeaderEntity.getPreInboundNo(), 0L);

            List<PreInboundLine> preInboundLineList = new ArrayList<PreInboundLine>();
            for (PreInboundLineEntity lineEntity : lineEntityList) {
                PreInboundLine line = new PreInboundLine();
                BeanUtils.copyProperties(lineEntity, line, CommonUtils.getNullPropertyNames(lineEntity));
                preInboundLineList.add(line);
            }

            PreInboundHeader header = new PreInboundHeader();
            BeanUtils.copyProperties(preInboundHeaderEntity, header, CommonUtils.getNullPropertyNames(preInboundHeaderEntity));
            header.setPreInboundLine(preInboundLineList);
            headerList.add(header);
        }

        return headerList;
    }

    /**
     * @param warehouseId
     * @param preInboundNo
     * @param refDocNumner
     * @return
     */
    public PreInboundHeader getPreInboundHeader(String warehouseId, String preInboundNo, String refDocNumner) {
        Optional<PreInboundHeaderEntity> preInboundHeaderEntity =
                preInboundHeaderRepository.findByWarehouseIdAndPreInboundNoAndRefDocNumberAndDeletionIndicator(warehouseId, preInboundNo, refDocNumner, 0L);

        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    ", warehouseId: " + warehouseId + " doesn't exist.");
        }
        PreInboundHeader preInboundHeader = getPreInboundLineItems(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    public String getReferenceDocumentTypeFromPreInboundHeader(String warehouseId, String preInboundNo, String refDocNumner) {
        return preInboundHeaderRepository.getReferenceDocumentTypeFromPreInboundHeader(warehouseId, preInboundNo, refDocNumner, 0L);
    }

    /**
     * @param preInboundNo
     * @param warehouseId
     * @return
     */
    public PreInboundHeader getPreInboundHeader(String preInboundNo, String warehouseId) {
        Optional<PreInboundHeaderEntity> preInboundHeaderEntity =
                preInboundHeaderRepository.findByPreInboundNoAndWarehouseIdAndDeletionIndicator(preInboundNo, warehouseId, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    ", warehouseId: " + warehouseId +
                    " doesn't exist.");
        }
        PreInboundHeader preInboundHeader = getPreInboundLineItems(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     * @param preInboundNo
     * @return
     */
    public PreInboundHeader getPreInboundHeaderByPreInboundNo(String preInboundNo) {
        Optional<PreInboundHeaderEntity> preInboundHeaderEntity =
                preInboundHeaderRepository.findByPreInboundNoAndDeletionIndicator(preInboundNo, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    " doesn't exist.");
        }
        PreInboundHeader preInboundHeader = getPreInboundLineItems(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     * @param warehouseId
     * @return
     */
    public List<PreInboundHeader> getPreInboundHeaderWithStatusId(String warehouseId) {
        List<PreInboundHeaderEntity> preInboundHeaderEntity =
                preInboundHeaderRepository.findByWarehouseIdAndStatusIdAndDeletionIndicator(warehouseId, 24L, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader with StatusID=24 & " +
                    " warehouseId: " + warehouseId +
                    " doesn't exist.");
        }
        List<PreInboundHeader> preInboundHeaderList = new ArrayList<PreInboundHeader>();
        for (PreInboundHeaderEntity dbPreInboundHeaderEntity : preInboundHeaderEntity) {
            PreInboundHeader preInboundHeader = getPreInboundLineItems(dbPreInboundHeaderEntity);
            preInboundHeaderList.add(preInboundHeader);
        }

        return preInboundHeaderList;
    }

    /**
     * @param warehouseId
     * @return
     */
    public PreInboundHeader getPreInboundHeaderByWarehouseId(String warehouseId) {
        PreInboundHeaderEntity preInboundHeaderEntity = preInboundHeaderRepository.findByWarehouseId(warehouseId);
        if (preInboundHeaderEntity == null) {
            throw new BadRequestException("The given PreInboundHeader ID : " +
                    ", warehouseId: " + warehouseId +
                    " doesn't exist.");
        }

        if (preInboundHeaderEntity != null && preInboundHeaderEntity.getDeletionIndicator() != null
                && preInboundHeaderEntity.getDeletionIndicator() == 0) {
            PreInboundHeader preInboundHeader = getPreInboundLineItems(preInboundHeaderEntity);
            return preInboundHeader;
        }
        return null;
    }

    /**
     * @param preInboundHeaderEntity
     * @return
     */
    private PreInboundHeader getPreInboundLineItems(PreInboundHeaderEntity preInboundHeaderEntity) {
        PreInboundHeader header = new PreInboundHeader();
        BeanUtils.copyProperties(preInboundHeaderEntity, header, CommonUtils.getNullPropertyNames(preInboundHeaderEntity));
        List<PreInboundLineEntity> lineEntityList = preInboundLineRepository.findByWarehouseIdAndPreInboundNoAndDeletionIndicator(
                preInboundHeaderEntity.getWarehouseId(), preInboundHeaderEntity.getPreInboundNo(), 0L);
        log.info("lineEntityList : " + lineEntityList);

        if (!lineEntityList.isEmpty()) {
            List<PreInboundLine> preInboundLineList = new ArrayList<PreInboundLine>();
            for (PreInboundLineEntity lineEntity : lineEntityList) {
                PreInboundLine line = new PreInboundLine();
                BeanUtils.copyProperties(lineEntity, line, CommonUtils.getNullPropertyNames(lineEntity));
                preInboundLineList.add(line);
            }

            header.setPreInboundLine(preInboundLineList);
        }
        return header;
    }

    /**
     * @param searchPreInboundHeader
     * @return
     * @throws ParseException
     */
    public List<PreInboundHeaderEntity> findPreInboundHeader(SearchPreInboundHeader searchPreInboundHeader) throws ParseException {
        if (searchPreInboundHeader.getStartCreatedOn() != null && searchPreInboundHeader.getEndCreatedOn() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchPreInboundHeader.getStartCreatedOn(), searchPreInboundHeader.getEndCreatedOn());
            searchPreInboundHeader.setStartCreatedOn(dates[0]);
            searchPreInboundHeader.setEndCreatedOn(dates[1]);
        }

        if (searchPreInboundHeader.getStartRefDocDate() != null && searchPreInboundHeader.getEndRefDocDate() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchPreInboundHeader.getStartRefDocDate(), searchPreInboundHeader.getEndRefDocDate());
            searchPreInboundHeader.setStartRefDocDate(dates[0]);
            searchPreInboundHeader.setEndRefDocDate(dates[1]);
        }

        PreInboundHeaderSpecification spec = new PreInboundHeaderSpecification(searchPreInboundHeader);
        List<PreInboundHeaderEntity> results = preInboundHeaderRepository.findAll(spec);
//		log.info("results: " + results);
        return results;
    }

    /**
     * @param searchPreInboundHeader
     * @return
     * @throws ParseException
     */
    //Streaming
    public Stream<PreInboundHeaderEntity> findPreInboundHeaderNew(SearchPreInboundHeader searchPreInboundHeader) throws ParseException {
        if (searchPreInboundHeader.getStartCreatedOn() != null && searchPreInboundHeader.getEndCreatedOn() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchPreInboundHeader.getStartCreatedOn(), searchPreInboundHeader.getEndCreatedOn());
            searchPreInboundHeader.setStartCreatedOn(dates[0]);
            searchPreInboundHeader.setEndCreatedOn(dates[1]);
        }

        if (searchPreInboundHeader.getStartRefDocDate() != null && searchPreInboundHeader.getEndRefDocDate() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchPreInboundHeader.getStartRefDocDate(), searchPreInboundHeader.getEndRefDocDate());
            searchPreInboundHeader.setStartRefDocDate(dates[0]);
            searchPreInboundHeader.setEndRefDocDate(dates[1]);
        }

        PreInboundHeaderSpecification spec = new PreInboundHeaderSpecification(searchPreInboundHeader);
        Stream<PreInboundHeaderEntity> results = preInboundHeaderRepository.stream(spec, PreInboundHeaderEntity.class);
//		log.info("results: " + results);
        return results;
    }

    /**
     * createPreInboundHeader
     *
     * @param newPreInboundHeader
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public PreInboundHeaderEntity createPreInboundHeader(AddPreInboundHeader newPreInboundHeader, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {

        PreInboundHeaderEntity dbPreInboundHeader = new PreInboundHeaderEntity();
        BeanUtils.copyProperties(newPreInboundHeader, dbPreInboundHeader, CommonUtils.getNullPropertyNames(newPreInboundHeader));

        // Fetch WH_ID value from INTEGRATIONINBOUND table and insert
        //	1. If WH_ID value is null in INTEGRATIONINBOUND table , insert a Harcoded value""110"""
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
        Warehouse dbWarehouse = idmasterService.getWarehouse(newPreInboundHeader.getWarehouseId(), authTokenForIDMasterService.getAccess_token());

        dbPreInboundHeader.setWarehouseId(dbWarehouse.getWarehouseId());
        dbPreInboundHeader.setLanguageId(dbWarehouse.getLanguageId());        // LANG_ID
        dbPreInboundHeader.setCompanyCode(dbWarehouse.getCompanyCode());    // C_ID
        dbPreInboundHeader.setPlantId(dbWarehouse.getPlantId());            // PLANT_ID
        dbPreInboundHeader.setDeletionIndicator(0L);
        dbPreInboundHeader.setCreatedBy(loginUserID);
        dbPreInboundHeader.setUpdatedBy(loginUserID);
        dbPreInboundHeader.setCreatedOn(new Date());
        dbPreInboundHeader.setUpdatedOn(new Date());
        return preInboundHeaderRepository.save(dbPreInboundHeader);
    }

    /**
     * @param preInboundNo
     * @param warehouseId
     * @param updatePreInboundHeader
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public PreInboundHeader updatePreInboundHeader(String preInboundNo, String warehouseId,
                                                   UpdatePreInboundHeader updatePreInboundHeader, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        PreInboundHeader dbPreInboundHeader = getPreInboundHeader(preInboundNo, warehouseId);
        PreInboundHeaderEntity dbEntity = copyBeanToHeaderEntity(dbPreInboundHeader);
        BeanUtils.copyProperties(updatePreInboundHeader, dbEntity, CommonUtils.getNullPropertyNames(updatePreInboundHeader));

        if (updatePreInboundHeader.getStatusId() == null) {
            dbEntity.setStatusId(7L); // Hardcoded as 7 during update
        }
        dbEntity.setUpdatedBy(loginUserID);
        dbEntity.setUpdatedOn(new Date());
        dbEntity = preInboundHeaderRepository.save(dbEntity);

        List<PreInboundLine> updatedPreInboundLineList = new ArrayList<>();
        for (PreInboundLine lineItem : updatePreInboundHeader.getPreInboundLine()) {
            // Get Lines items from DB
            UpdatePreInboundLine updatePreInboundLine = new UpdatePreInboundLine();
            BeanUtils.copyProperties(lineItem, updatePreInboundLine, CommonUtils.getNullPropertyNames(lineItem));

            // CONT_NO value entered in PREINBOUNDHEADER
            updatePreInboundLine.setContainerNo(dbEntity.getContainerNo());
            if (updatePreInboundHeader.getStatusId() == null) {
                updatePreInboundLine.setStatusId(7L); // Hardcoded as 7 during update
            }

            PreInboundLineEntity updatedLineEntity = preInboundLineService.updatePreInboundLine(preInboundNo, warehouseId,
                    lineItem.getRefDocNumber(), lineItem.getLineNo(), lineItem.getItemCode(),
                    updatePreInboundLine, loginUserID);
            lineItem = copyLineEntityToBean(updatedLineEntity);
            updatedPreInboundLineList.add(lineItem);
        }

        dbPreInboundHeader = copyHeaderEntityToBean(dbEntity);
        dbPreInboundHeader.setPreInboundLine(updatedPreInboundLineList);
        return dbPreInboundHeader;
    }

    /**
     * @param preInboundNo
     * @param warehousId
     * @param statusId
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public PreInboundHeader updatePreInboundHeader(String preInboundNo, String warehousId, String refDocNumner, Long statusId, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        PreInboundHeader dbPreInboundHeader = getPreInboundHeader(warehousId, preInboundNo, refDocNumner);
        PreInboundHeaderEntity dbEntity = copyBeanToHeaderEntity(dbPreInboundHeader);
        dbEntity.setStatusId(statusId);
        dbEntity.setUpdatedBy(loginUserID);
        dbEntity.setUpdatedOn(new Date());
        dbEntity = preInboundHeaderRepository.save(dbEntity);
        dbPreInboundHeader = copyHeaderEntityToBean(dbEntity);
        return dbPreInboundHeader;
    }

    /**
     * deletePreInboundHeader
     *
     * @param loginUserID
     * @param preInboundNo
     */
    public void deletePreInboundHeader(String preInboundNo, String warehousId, String loginUserID) {
        PreInboundHeader preInboundHeader = getPreInboundHeader(preInboundNo, warehousId);
        PreInboundHeaderEntity dbEntity = copyBeanToHeaderEntity(preInboundHeader);
        if (dbEntity != null) {
            dbEntity.setDeletionIndicator(1L);
            dbEntity.setUpdatedBy(loginUserID);
            preInboundHeaderRepository.save(dbEntity);
        } else {
            throw new EntityNotFoundException("Error in deleting Id: " + preInboundNo);
        }
    }

    /**
     * @param refDocNumber
     * @param inboundIntegrationHeader
     * @return
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    @Transactional
    public InboundHeader processInboundReceived(String refDocNumber, InboundIntegrationHeader inboundIntegrationHeader)
            throws IllegalAccessException, InvocationTargetException, BadRequestException, Exception {
        /*
         * Checking whether received refDocNumber processed already.
         */
        Optional<PreInboundHeaderEntity> orderProcessedStatus = preInboundHeaderRepository.findByRefDocNumberAndDeletionIndicator(refDocNumber, 0);
        if (!orderProcessedStatus.isEmpty()) {
            orderService.updateProcessedInboundOrder(refDocNumber);
            throw new BadRequestException("Order :" + refDocNumber + " already processed. Reprocessing can't be allowed.");
        }

        String warehouseId = inboundIntegrationHeader.getWarehouseID();
        log.info("warehouseId : " + warehouseId);

        // Fetch ITM_CODE inserted in INBOUNDINTEGRATION table and pass the ITM_CODE in IMBASICDATA1 table and
        // validate the ITM_CODE result is Not Null
        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        log.info("authTokenForMastersService : " + authTokenForMastersService);
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();

        Warehouse warehouse = idmasterService.getWarehouse(warehouseId, authTokenForIDMasterService.getAccess_token());
        log.info("warehouse : " + warehouse);
        if (warehouse == null) {
            log.info("warehouse not found.");
            throw new BadRequestException("Warehouse cannot be null.");
        }

        // Getting PreInboundNo from NumberRangeTable
        String preInboundNo = getPreInboundNo(warehouseId);

        List<PreInboundLineEntity> overallCreatedPreInboundLineList = new ArrayList<>();
        for (InboundIntegrationLine inboundIntegrationLine : inboundIntegrationHeader.getInboundIntegrationLine()) {
            log.info("inboundIntegrationLine : " + inboundIntegrationLine);
            ImBasicData1 imBasicData1 =
                    mastersService.getImBasicData1ByItemCode(inboundIntegrationLine.getItemCode(), warehouseId,
                            authTokenForMastersService.getAccess_token());
            log.info("imBasicData1 exists: " + imBasicData1);

            // If ITM_CODE value is Null, then insert a record in IMBASICDATA1 table as below
            if (imBasicData1 == null) {
                imBasicData1 = new ImBasicData1();
                imBasicData1.setLanguageId("EN");                                            // LANG_ID
                imBasicData1.setWarehouseId(warehouseId);                                    // WH_ID
                imBasicData1.setCompanyCodeId(warehouse.getCompanyCode());                    // C_ID
                imBasicData1.setPlantId(warehouse.getPlantId());                            // PLANT_ID
                imBasicData1.setItemCode(inboundIntegrationLine.getItemCode());                // ITM_CODE
                imBasicData1.setUomId(inboundIntegrationLine.getUom());                    // UOM_ID
                imBasicData1.setDescription(inboundIntegrationLine.getItemText());            // ITEM_TEXT
                imBasicData1.setManufacturerPartNo(inboundIntegrationLine.getManufacturerPartNo());        // MFR_PART
                imBasicData1.setStatusId(1L);                                                // STATUS_ID
                ImBasicData1 createdImBasicData1 =
                        mastersService.createImBasicData1(imBasicData1, "MW_AMS", authTokenForMastersService.getAccess_token());
                log.info("ImBasicData1 created: " + createdImBasicData1);
            }

            /*-------------Insertion of BOM item in PREINBOUNDLINE table---------------------------------------------------------*/
            /*
             * Before inserting the record into Preinbound table, fetch ITM_CODE from InboundIntegrationHeader (MONGO) table and
             * pass into BOMHEADER table as PAR_ITM_CODE and validate record is Not Null
             */
            BomHeader bomHeader = mastersService.getBomHeader(inboundIntegrationLine.getItemCode(), warehouseId, authTokenForMastersService.getAccess_token());
            log.info("bomHeader [BOM] : " + bomHeader);
            if (bomHeader != null) {
                BomLine[] bomLine = mastersService.getBomLine(bomHeader.getBomNumber(), bomHeader.getWarehouseId(),
                        authTokenForMastersService.getAccess_token());
                List<PreInboundLineEntity> toBeCreatedPreInboundLineList = new ArrayList<>();
                for (BomLine dbBomLine : bomLine) {
                    PreInboundLineEntity preInboundLineEntity = createPreInboundLineBOMBased(warehouse.getCompanyCode(),
                            warehouse.getPlantId(), preInboundNo, inboundIntegrationHeader, dbBomLine, inboundIntegrationLine);
                    log.info("preInboundLineEntity [BOM] : " + preInboundLineEntity);
                    toBeCreatedPreInboundLineList.add(preInboundLineEntity);
                }

                // Batch Insert - PreInboundLines
                if (!toBeCreatedPreInboundLineList.isEmpty()) {
                    List<PreInboundLineEntity> createdPreInboundLine = preInboundLineRepository.saveAll(toBeCreatedPreInboundLineList);
                    log.info("createdPreInboundLine [BOM] : " + createdPreInboundLine);
                    overallCreatedPreInboundLineList.addAll(createdPreInboundLine);
                }
            }
        }

        /*
         * Append PREINBOUNDLINE table through below logic
         */
        List<PreInboundLineEntity> toBeCreatedPreInboundLineList = new ArrayList<>();
        for (InboundIntegrationLine inboundIntegrationLine : inboundIntegrationHeader.getInboundIntegrationLine()) {
            toBeCreatedPreInboundLineList.add(createPreInboundLine(warehouse.getCompanyCode(),
                    warehouse.getPlantId(), preInboundNo, inboundIntegrationHeader, inboundIntegrationLine));
        }

        log.info("toBeCreatedPreInboundLineList [API] : " + toBeCreatedPreInboundLineList);

        // Batch Insert - PreInboundLines
        if (!toBeCreatedPreInboundLineList.isEmpty()) {
            List<PreInboundLineEntity> createdPreInboundLine = preInboundLineRepository.saveAll(toBeCreatedPreInboundLineList);
            log.info("createdPreInboundLine [API] : " + createdPreInboundLine);
            overallCreatedPreInboundLineList.addAll(createdPreInboundLine);
        }

        /*------------------Insert into PreInboundHeader table-----------------------------*/
        PreInboundHeaderEntity createdPreInboundHeader = createPreInboundHeader(warehouse.getCompanyCode(), warehouse.getPlantId(), preInboundNo,
                inboundIntegrationHeader);
        log.info("preInboundHeader Created : " + createdPreInboundHeader);

        /*------------------Insert into Inbound Header And Line----------------------------*/
        InboundHeader createdInboundHeader = createInbounHeaderAndLine(createdPreInboundHeader, overallCreatedPreInboundLineList);

        // Inserting into InboundLog Table.
        InboundIntegrationLog createdInboundIntegrationLog = createInboundIntegrationLog(createdPreInboundHeader);

//		if (createdInboundIntegrationLog != null) {
//			inboundIntegrationHeader.setProcessedStatusId(1L);
//			inboundIntegrationHeader.setOrderProcessedOn(new Date());
//			mongoRepository.save(inboundIntegrationHeader);
//		}

        return createdInboundHeader;
    }

    /**
     * @param companyCode
     * @param plantID
     * @param preInboundNo
     * @param inboundIntegrationHeader
     * @param bomLine
     * @param inboundIntegrationLine
     * @return
     * @throws ParseException
     */
    private PreInboundLineEntity createPreInboundLineBOMBased(String companyCode, String plantID, String preInboundNo,
                                                              InboundIntegrationHeader inboundIntegrationHeader, BomLine bomLine, InboundIntegrationLine inboundIntegrationLine) throws ParseException {
        PreInboundLineEntity preInboundLine = new PreInboundLineEntity();
        Warehouse warehouse = getWarehouse(inboundIntegrationHeader.getWarehouseID());

        preInboundLine.setLanguageId(warehouse.getLanguageId());
        preInboundLine.setCompanyCode(companyCode);
        preInboundLine.setPlantId(plantID);
        preInboundLine.setWarehouseId(inboundIntegrationHeader.getWarehouseID());
        preInboundLine.setRefDocNumber(inboundIntegrationHeader.getRefDocumentNo());
        preInboundLine.setInboundOrderTypeId(inboundIntegrationHeader.getInboundOrderTypeId());

        // PRE_IB_NO
        preInboundLine.setPreInboundNo(preInboundNo);

        // IB__LINE_NO
        preInboundLine.setLineNo(Long.valueOf(inboundIntegrationLine.getLineReference()));

        // ITM_CODE
        preInboundLine.setItemCode(bomLine.getChildItemCode());

        // ITEM_TEXT - Pass CHL_ITM_CODE as ITM_CODE in IMBASICDATA1 table and fetch ITEM_TEXT and insert
        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        ImBasicData1 imBasicData1 =
                mastersService.getImBasicData1ByItemCode(inboundIntegrationLine.getItemCode(),
                        inboundIntegrationHeader.getWarehouseID(),
                        authTokenForMastersService.getAccess_token());
        preInboundLine.setItemDescription(imBasicData1.getDescription());

        // MFR
        preInboundLine.setManufacturerPartNo(imBasicData1.getManufacturerPartNo());

        // ORD_QTY
        double orderQuantity = inboundIntegrationLine.getOrderedQty() * bomLine.getChildItemQuantity();
        preInboundLine.setOrderQty(orderQuantity);

        // ORD_UOM
        preInboundLine.setOrderUom(inboundIntegrationLine.getUom());

        // EA_DATE
        preInboundLine.setExpectedArrivalDate(inboundIntegrationLine.getExpectedDate());

        // STCK_TYP_ID
        preInboundLine.setStockTypeId(1L);

        // SP_ST_IND_ID
        preInboundLine.setSpecialStockIndicatorId(1L);

        // STATUS_ID
        preInboundLine.setStatusId(6L);

        // REF_FIELD_1
        preInboundLine.setReferenceField1("CHILD ITEM");

        // REF_FIELD_2
        preInboundLine.setReferenceField2("BOM ITEM");

        // REF_FIELD_4
        preInboundLine.setReferenceField4(inboundIntegrationLine.getSalesOrderReference());

        preInboundLine.setDeletionIndicator(0L);
        preInboundLine.setCreatedBy("MW_AMS");
        preInboundLine.setCreatedOn(new Date());
        return preInboundLine;
    }

    /**
     * PreInboundLine Insert
     *
     * @param companyCode
     * @param plantID
     * @param preInboundNo
     * @param inboundIntegrationHeader
     * @return
     * @throws ParseException
     */
    private PreInboundLineEntity createPreInboundLine(String companyCode, String plantID, String preInboundNo,
                                                      InboundIntegrationHeader inboundIntegrationHeader, InboundIntegrationLine inboundIntegrationLine) throws ParseException {
        PreInboundLineEntity preInboundLine = new PreInboundLineEntity();
        Warehouse warehouse = getWarehouse(inboundIntegrationHeader.getWarehouseID());

        preInboundLine.setLanguageId(warehouse.getLanguageId());
        preInboundLine.setCompanyCode(companyCode);
        preInboundLine.setPlantId(plantID);
        preInboundLine.setWarehouseId(inboundIntegrationHeader.getWarehouseID());
        preInboundLine.setRefDocNumber(inboundIntegrationHeader.getRefDocumentNo());
        preInboundLine.setInboundOrderTypeId(inboundIntegrationHeader.getInboundOrderTypeId());

        // PRE_IB_NO
        preInboundLine.setPreInboundNo(preInboundNo);

        // IB__LINE_NO
        preInboundLine.setLineNo(Long.valueOf(inboundIntegrationLine.getLineReference()));

        // ITM_CODE
        preInboundLine.setItemCode(inboundIntegrationLine.getItemCode());

        // ITEM_TEXT - Pass CHL_ITM_CODE as ITM_CODE in IMBASICDATA1 table and fetch ITEM_TEXT and insert
        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        ImBasicData1 imBasicData1 =
                mastersService.getImBasicData1ByItemCode(inboundIntegrationLine.getItemCode(),
                        inboundIntegrationHeader.getWarehouseID(),
                        authTokenForMastersService.getAccess_token());
        preInboundLine.setItemDescription(imBasicData1.getDescription());

        // MFR_PART
        preInboundLine.setManufacturerPartNo(inboundIntegrationLine.getManufacturerPartNo());

        // PARTNER_CODE
        preInboundLine.setBusinessPartnerCode(inboundIntegrationLine.getSupplierCode());

        // ORD_QTY
        preInboundLine.setOrderQty(inboundIntegrationLine.getOrderedQty());

        // ORD_UOM
        preInboundLine.setOrderUom(inboundIntegrationLine.getUom());

        // STCK_TYP_ID
        preInboundLine.setStockTypeId(1L);

        // SP_ST_IND_ID
        preInboundLine.setSpecialStockIndicatorId(1L);

        // EA_DATE
        log.info("inboundIntegrationLine.getExpectedDate() : " + inboundIntegrationLine.getExpectedDate());
        preInboundLine.setExpectedArrivalDate(inboundIntegrationLine.getExpectedDate());

        // ITM_CASE_QTY
        preInboundLine.setItemCaseQty(inboundIntegrationLine.getItemCaseQty());

        // REF_FIELD_4
        preInboundLine.setReferenceField4(inboundIntegrationLine.getSalesOrderReference());

        // STATUS_ID
        preInboundLine.setStatusId(6L);
        preInboundLine.setDeletionIndicator(0L);
        preInboundLine.setCreatedBy("MW_AMS");
        preInboundLine.setCreatedOn(new Date());

        log.info("preInboundLine : " + preInboundLine);
        return preInboundLine;
    }

    /**
     * @param companyCode
     * @param plantID
     * @param preInboundNo
     * @param inboundIntegrationHeader
     * @return
     */
    private PreInboundHeaderEntity createPreInboundHeader(String companyCode, String plantID, String preInboundNo,
                                                          InboundIntegrationHeader inboundIntegrationHeader) {
        PreInboundHeaderEntity preInboundHeader = new PreInboundHeaderEntity();
        Warehouse warehouse = getWarehouse(inboundIntegrationHeader.getWarehouseID());

        preInboundHeader.setLanguageId(warehouse.getLanguageId());                                    // LANG_ID
        preInboundHeader.setWarehouseId(inboundIntegrationHeader.getWarehouseID());
        preInboundHeader.setCompanyCode(companyCode);
        preInboundHeader.setPlantId(plantID);
        preInboundHeader.setRefDocNumber(inboundIntegrationHeader.getRefDocumentNo());
        preInboundHeader.setPreInboundNo(preInboundNo);                                                // PRE_IB_NO
        preInboundHeader.setReferenceDocumentType(inboundIntegrationHeader.getRefDocumentType());    // REF_DOC_TYP - Hard Coded Value "ASN"
        preInboundHeader.setInboundOrderTypeId(inboundIntegrationHeader.getInboundOrderTypeId());    // IB_ORD_TYP_ID
        preInboundHeader.setRefDocDate(inboundIntegrationHeader.getOrderReceivedOn());                // REF_DOC_DATE
        preInboundHeader.setStatusId(6L);
        preInboundHeader.setDeletionIndicator(0L);
        preInboundHeader.setCreatedBy("MW_AMS");
        preInboundHeader.setCreatedOn(new Date());
        PreInboundHeaderEntity createdPreInboundHeader = preInboundHeaderRepository.save(preInboundHeader);
        log.info("createdPreInboundHeader : " + createdPreInboundHeader);
        return createdPreInboundHeader;
    }

    /**
     * @param preInboundHeader
     * @param preInboundLine
     * @return
     */
    private InboundHeader createInbounHeaderAndLine(PreInboundHeaderEntity preInboundHeader, List<PreInboundLineEntity> preInboundLine) {
        InboundHeader inboundHeader = new InboundHeader();
        BeanUtils.copyProperties(preInboundHeader, inboundHeader, CommonUtils.getNullPropertyNames(preInboundHeader));

        // Status ID
        inboundHeader.setStatusId(6L);
        inboundHeader.setDeletionIndicator(0L);
        inboundHeader.setCreatedBy(preInboundHeader.getCreatedBy());
        inboundHeader.setCreatedOn(preInboundHeader.getCreatedOn());
        InboundHeader createdInboundHeader = inboundHeaderRepository.save(inboundHeader);
        log.info("createdInboundHeader : " + createdInboundHeader);

        /*
         * Inbound Line Table Insert
         */
        List<InboundLine> toBeCreatedInboundLineList = new ArrayList<>();
        for (PreInboundLineEntity createdPreInboundLine : preInboundLine) {
            InboundLine inboundLine = new InboundLine();
            BeanUtils.copyProperties(createdPreInboundLine, inboundLine, CommonUtils.getNullPropertyNames(createdPreInboundLine));

            inboundLine.setOrderQty(createdPreInboundLine.getOrderQty());
            inboundLine.setOrderUom(createdPreInboundLine.getOrderUom());
            inboundLine.setDescription(createdPreInboundLine.getItemDescription());
            inboundLine.setVendorCode(createdPreInboundLine.getBusinessPartnerCode());
            inboundLine.setReferenceField4(createdPreInboundLine.getReferenceField4());
            inboundLine.setDeletionIndicator(0L);
            inboundLine.setCreatedBy(preInboundHeader.getCreatedBy());
            inboundLine.setCreatedOn(preInboundHeader.getCreatedOn());
            toBeCreatedInboundLineList.add(inboundLine);
        }

        List<InboundLine> createdInboundLine = inboundLineRepository.saveAll(toBeCreatedInboundLineList);
        log.info("createdInboundLine : " + createdInboundLine);

        return createdInboundHeader;
    }

    /**
     * @param inputPreInboundLines
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public StagingHeader processASN(List<AddPreInboundLine> inputPreInboundLines, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        boolean isPreInboundHeaderUpdated = false;
        boolean isPreInboundLineUpdated = false;

        // Update PREINBOUNDHEADER and PREINBOUNDLINE table with STATUS_ID = 05 and update the other fields from UI
        // PREINBOUNDLINE Update
        String preInboundNo = null;
        String containerNo = null;
        String warehouseId = null;
        for (AddPreInboundLine preInboundLine : inputPreInboundLines) {
            PreInboundLineEntity objUpdatePreInboundLine = new PreInboundLineEntity();
            BeanUtils.copyProperties(preInboundLine, objUpdatePreInboundLine, CommonUtils.getNullPropertyNames(preInboundLine));
            objUpdatePreInboundLine.setCompanyCode(getCompanyCode());
            objUpdatePreInboundLine.setStatusId(5L);
            objUpdatePreInboundLine.setUpdatedBy(loginUserID);
            objUpdatePreInboundLine.setUpdatedOn(new Date());
            PreInboundLineEntity updatedPreInboundLine = preInboundLineRepository.save(objUpdatePreInboundLine);
            log.info("preInboundLine updated: " + updatedPreInboundLine);
            if (updatedPreInboundLine != null) {
                isPreInboundLineUpdated = true;
                preInboundNo = updatedPreInboundLine.getPreInboundNo();
                containerNo = updatedPreInboundLine.getContainerNo();
                warehouseId = updatedPreInboundLine.getWarehouseId();
            }
        }

        // PREINBOUNDHEADER Update
//		PreInboundHeader preInboundHeader = getPreInboundHeaderByPreInboundNo (preInboundNo);
        PreInboundHeader preInboundHeader = getPreInboundHeader(preInboundNo, warehouseId);
        log.info("preInboundHeader---found-------> : " + preInboundHeader);

        PreInboundHeaderEntity preInboundHeaderEntity = copyBeanToHeaderEntity(preInboundHeader);
        preInboundHeaderEntity.setContainerNo(containerNo);
        preInboundHeaderEntity.setStatusId(5L);
        PreInboundHeaderEntity updatedPreInboundHeaderEntity = preInboundHeaderRepository.save(preInboundHeaderEntity);
        log.info("updatedPreInboundHeaderEntity---@------> : " + updatedPreInboundHeaderEntity);
        if (updatedPreInboundHeaderEntity != null) {
            isPreInboundHeaderUpdated = true;
        }

        // Update INBOUNDHEADER and INBOUNDLINE table
        if (isPreInboundHeaderUpdated && isPreInboundLineUpdated) {
            UpdateInboundHeader updateInboundHeader = new UpdateInboundHeader();
            updateInboundHeader.setContainerNo(containerNo);
            updateInboundHeader.setStatusId(5L);

            // warehouseId, refDocNumber, preInboundNo, loginUserID, updateInboundHeader
            InboundHeader updatedInboundHeader =
                    inboundHeaderService.updateInboundHeader(preInboundHeader.getWarehouseId(), preInboundHeader.getRefDocNumber(),
                            preInboundNo, loginUserID, updateInboundHeader);
            log.info("updatedInboundHeader : " + updatedInboundHeader);

            // INBOUNDLINE table update
            for (AddPreInboundLine dbPreInboundLine : inputPreInboundLines) {
                InboundLine inboundLine = inboundLineService.getInboundLine(preInboundHeader.getWarehouseId(), preInboundHeader.getRefDocNumber(),
                        preInboundNo, dbPreInboundLine.getLineNo(), dbPreInboundLine.getItemCode());
                inboundLine.setContainerNo(dbPreInboundLine.getContainerNo());
                inboundLine.setInvoiceNo(dbPreInboundLine.getInvoiceNo());
                inboundLine.setStatusId(5L);

                // warehouseId, refDocNumber, preInboundNo, lineNo, itemCode, loginUserID, updateInboundLine
                InboundLine updatedInboundLine = inboundLineRepository.save(inboundLine);
                log.info("updatedInboundLine updated: " + updatedInboundLine);
            }
        }

        StagingHeader stagingHeader = new StagingHeader();
        BeanUtils.copyProperties(preInboundHeader, stagingHeader, CommonUtils.getNullPropertyNames(preInboundHeader));
        stagingHeader.setCompanyCode(getCompanyCode());

        // STG_NO
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
        UserManagement userManagement = getUserManagement(loginUserID, preInboundHeader.getWarehouseId());

        long NUMBER_RANGE_CODE = 3;
        WAREHOUSEID_NUMBERRANGE = userManagement.getWarehouseId();
        String nextRangeNumber = getNextRangeNumber(NUMBER_RANGE_CODE, WAREHOUSEID_NUMBERRANGE, authTokenForIDMasterService.getAccess_token());
        stagingHeader.setStagingNo(nextRangeNumber);

        // GR_MTD
        stagingHeader.setGrMtd("INTEGRATION");

        // STATUS_ID
        stagingHeader.setStatusId(12L);
        stagingHeader.setCreatedBy(preInboundHeader.getCreatedBy());
        stagingHeader.setCreatedOn(preInboundHeader.getCreatedOn());
        return stagingHeaderRepository.save(stagingHeader);
    }

    /**
     * @param refDocNumber
     */
    public void updateASN(String refDocNumber) {
        List<PreInboundHeader> preInboundHeaders = getPreInboundHeaders();
        List<PreInboundHeaderEntity> preInboundHeadersEntityList = createEntityList(preInboundHeaders);
        preInboundHeaders.forEach(preibheaders -> preibheaders.setReferenceField1(refDocNumber));
        preInboundHeaderRepository.saveAll(preInboundHeadersEntityList);
    }

    /**
     * @return
     */
    private String getPreInboundNo(String warehouseId) {
        /*
         * Pass WH_ID - User logged in WH_ID and NUM_RAN_CODE = 2 values in NUMBERRANGE table and
         * fetch NUM_RAN_CURRENT value of FISCALYEAR = CURRENT YEAR and add +1and then
         * update in PREINBOUNDHEADER table
         */
        try {
            AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
            String nextRangeNumber = getNextRangeNumber(2, warehouseId, authTokenForIDMasterService.getAccess_token());
            return nextRangeNumber;
        } catch (Exception e) {
            throw new BadRequestException("Error on Number generation." + e.toString());
        }
    }

    /**
     * @param createdPreInboundHeader
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public InboundIntegrationLog createInboundIntegrationLog(PreInboundHeaderEntity createdPreInboundHeader)
            throws IllegalAccessException, InvocationTargetException {
        InboundIntegrationLog dbInboundIntegrationLog = new InboundIntegrationLog();
        dbInboundIntegrationLog.setLanguageId("EN");
        dbInboundIntegrationLog.setCompanyCodeId(createdPreInboundHeader.getCompanyCode());
        dbInboundIntegrationLog.setPlantId(createdPreInboundHeader.getPlantId());
        dbInboundIntegrationLog.setWarehouseId(createdPreInboundHeader.getWarehouseId());
        dbInboundIntegrationLog.setIntegrationLogNumber(createdPreInboundHeader.getPreInboundNo());
        dbInboundIntegrationLog.setRefDocNumber(createdPreInboundHeader.getRefDocNumber());
        dbInboundIntegrationLog.setOrderReceiptDate(createdPreInboundHeader.getCreatedOn());
        dbInboundIntegrationLog.setIntegrationStatus("SUCCESS");
        dbInboundIntegrationLog.setOrderReceiptDate(createdPreInboundHeader.getCreatedOn());
        dbInboundIntegrationLog.setDeletionIndicator(0L);
        dbInboundIntegrationLog.setCreatedBy(createdPreInboundHeader.getCreatedBy());
        dbInboundIntegrationLog.setCreatedOn(new Date());
        dbInboundIntegrationLog = inboundIntegrationLogRepository.save(dbInboundIntegrationLog);
        log.info("dbInboundIntegrationLog : " + dbInboundIntegrationLog);
        return dbInboundIntegrationLog;
    }

    /**
     * @param inbound
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public InboundIntegrationLog createInboundIntegrationLog(InboundIntegrationHeader inbound)
            throws IllegalAccessException, InvocationTargetException {
        com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse =
                getWarehouse(inbound.getCompanyCode(), inbound.getBranchCode());
        if (warehouse == null) {
            throw new BadRequestException("Warehouse not found : " + inbound.getWarehouseID());
        }
        InboundIntegrationLog dbInboundIntegrationLog = new InboundIntegrationLog();
        dbInboundIntegrationLog.setLanguageId("EN");
        dbInboundIntegrationLog.setCompanyCodeId(warehouse.getCompanyCodeId());
        dbInboundIntegrationLog.setPlantId(warehouse.getPlantId());
        dbInboundIntegrationLog.setWarehouseId(warehouse.getWarehouseId());
        dbInboundIntegrationLog.setIntegrationLogNumber(inbound.getRefDocumentNo());
        dbInboundIntegrationLog.setRefDocNumber(inbound.getRefDocumentNo());
        dbInboundIntegrationLog.setOrderReceiptDate(inbound.getOrderProcessedOn());
        dbInboundIntegrationLog.setIntegrationStatus("FAILED");
        dbInboundIntegrationLog.setOrderReceiptDate(inbound.getOrderProcessedOn());
        dbInboundIntegrationLog.setDeletionIndicator(0L);
        dbInboundIntegrationLog.setCreatedBy("MSD_API");
        dbInboundIntegrationLog.setCreatedOn(new Date());
        dbInboundIntegrationLog = inboundIntegrationLogRepository.save(dbInboundIntegrationLog);
        log.info("dbInboundIntegrationLog : " + dbInboundIntegrationLog);
        return dbInboundIntegrationLog;
    }

    /**
     * @param preInboundHeaderList
     * @return
     */
    private List<PreInboundHeader> createBeanList(List<PreInboundHeaderEntity> preInboundHeaderList) {
        List<PreInboundHeader> listPreInboundHeader = new ArrayList<>();
        for (PreInboundHeaderEntity preInboundHeaderEntity : preInboundHeaderList) {
            PreInboundHeader preInboundHeader = copyHeaderEntityToBean(preInboundHeaderEntity);
            listPreInboundHeader.add(preInboundHeader);
        }
        return listPreInboundHeader;
    }

    private List<PreInboundLine> createBeanListAsLine(List<PreInboundLineEntity> preInboundLineEntityList) {
        List<PreInboundLine> listPreInboundLine = new ArrayList<>();
        for (PreInboundLineEntity preInboundLineEntity : preInboundLineEntityList) {
            PreInboundLine preInboundLine = copyLineEntityToBean(preInboundLineEntity);
            listPreInboundLine.add(preInboundLine);
        }
        return listPreInboundLine;
    }

    private List<PreInboundHeaderEntity> createEntityList(List<PreInboundHeader> preInboundHeaderList) {
        List<PreInboundHeaderEntity> listPreInboundHeaderEntity = new ArrayList<>();
        for (PreInboundHeader preInboundHeader : preInboundHeaderList) {
            PreInboundHeaderEntity newPreInboundHeaderEntity = copyBeanToHeaderEntity(preInboundHeader);
            listPreInboundHeaderEntity.add(newPreInboundHeaderEntity);
        }
        return listPreInboundHeaderEntity;
    }

    private PreInboundHeader copyHeaderEntityToBean(PreInboundHeaderEntity preInboundHeaderEntity) {
        PreInboundHeader preInboundHeader = new PreInboundHeader();
        BeanUtils.copyProperties(preInboundHeaderEntity, preInboundHeader, CommonUtils.getNullPropertyNames(preInboundHeaderEntity));
        return preInboundHeader;
    }

    private PreInboundLine copyLineEntityToBean(PreInboundLineEntity preInboundLineEntity) {
        PreInboundLine preInboundLine = new PreInboundLine();
        BeanUtils.copyProperties(preInboundLineEntity, preInboundLine, CommonUtils.getNullPropertyNames(preInboundLineEntity));
        return preInboundLine;
    }

    private PreInboundHeaderEntity copyBeanToHeaderEntity(PreInboundHeader preInboundHeader) {
        PreInboundHeaderEntity preInboundHeaderEntity = new PreInboundHeaderEntity();
        BeanUtils.copyProperties(preInboundHeader, preInboundHeaderEntity, CommonUtils.getNullPropertyNames(preInboundHeader));
        return preInboundHeaderEntity;
    }

    private PreInboundLineEntity copyBeanToLineEntity(PreInboundLine preInboundLine) {
        PreInboundLineEntity preInboundLineEntity = new PreInboundLineEntity();
        BeanUtils.copyProperties(preInboundLine, preInboundLineEntity, CommonUtils.getNullPropertyNames(preInboundLine));
        return preInboundLineEntity;
    }

    //========================================================================V2====================================================================

    /**
     * getPreInboundHeaders
     *
     * @return
     */
    public List<PreInboundHeaderEntityV2> getPreInboundHeadersV2() {
        List<PreInboundHeaderEntityV2> preInboundHeaderEntityList = preInboundHeaderV2Repository.findAll();
        preInboundHeaderEntityList = preInboundHeaderEntityList.stream()
                .filter(n -> n.getDeletionIndicator() != null && n.getDeletionIndicator() == 0)
                .collect(Collectors.toList());

        return preInboundHeaderEntityList;
    }

    /**
     * @param warehouseId
     * @param preInboundNo
     * @param refDocNumner
     * @return
     */
    public PreInboundHeaderV2 getPreInboundHeaderV2(String warehouseId, String preInboundNo, String refDocNumner) {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByWarehouseIdAndPreInboundNoAndRefDocNumberAndDeletionIndicator(warehouseId, preInboundNo, refDocNumner, 0L);

        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    ", warehouseId: " + warehouseId + " doesn't exist.");
        }
        PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preInboundNo
     * @param refDocNumber
     * @return
     */
    public PreInboundHeaderV2 getPreInboundHeaderV2(String companyCode, String plantId, String languageId, String warehouseId, String preInboundNo, String refDocNumber) {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByCompanyCodeAndPlantIdAndLanguageIdAndWarehouseIdAndPreInboundNoAndRefDocNumberAndDeletionIndicator(
                        companyCode, plantId, languageId, warehouseId, preInboundNo, refDocNumber, 0L);

        if (preInboundHeaderEntity.isEmpty()) {
            // Exception log
            createPreInboundHeaderLog1(languageId, companyCode, plantId, warehouseId, refDocNumber, preInboundNo,
                    "PreInboundHeaderV2 with given values doesn't exists - " + refDocNumber);
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    ", warehouseId: " + warehouseId + " doesn't exist.");
        }
        PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param preInboundNo
     * @param refDocNumber
     * @return
     */
    public PreInboundHeaderEntityV2 getPreInboundHeaderForReversalV2(String companyCode, String plantId, String languageId, String warehouseId, String preInboundNo, String refDocNumber) {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByCompanyCodeAndPlantIdAndLanguageIdAndWarehouseIdAndPreInboundNoAndRefDocNumberAndDeletionIndicator(
                        companyCode, plantId, languageId, warehouseId, preInboundNo, refDocNumber, 0L);

        if (preInboundHeaderEntity.isEmpty()) {
            return null;
        }

        return preInboundHeaderEntity.get();
    }

    /**
     * @param preInboundNo
     * @param warehouseId
     * @return
     */
    public PreInboundHeaderV2 getPreInboundHeaderV2(String preInboundNo, String warehouseId,
                                                    String companyCode, String plantId, String languageId) {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByPreInboundNoAndWarehouseIdAndCompanyCodeAndPlantIdAndLanguageIdAndDeletionIndicator(
                        preInboundNo, warehouseId, companyCode, plantId, languageId, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    ", warehouseId: " + warehouseId +
                    " doesn't exist.");
        }
        PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     * @param preInboundNo
     * @param warehouseId
     * @return
     */
    public PreInboundHeaderV2 getPreInboundHeaderV2(String preInboundNo, String warehouseId) {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByPreInboundNoAndWarehouseIdAndDeletionIndicator(preInboundNo, warehouseId, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    ", warehouseId: " + warehouseId +
                    " doesn't exist.");
        }
        PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     * @param preInboundNo
     * @return
     */
    public PreInboundHeaderV2 getPreInboundHeaderByPreInboundNoV2(String preInboundNo) {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByPreInboundNoAndDeletionIndicator(preInboundNo, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader ID : preInboundNo : " + preInboundNo +
                    " doesn't exist.");
        }
        PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(preInboundHeaderEntity.get());
        return preInboundHeader;
    }

    /**
     * @param warehouseId
     * @return
     */
    public List<PreInboundHeaderV2> getPreInboundHeaderWithStatusIdV2(String warehouseId) {
        List<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByWarehouseIdAndStatusIdAndDeletionIndicator(warehouseId, 24L, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader with StatusID=24 & " +
                    " warehouseId: " + warehouseId +
                    " doesn't exist.");
        }
        List<PreInboundHeaderV2> preInboundHeaderList = new ArrayList<PreInboundHeaderV2>();
        for (PreInboundHeaderEntityV2 dbPreInboundHeaderEntity : preInboundHeaderEntity) {
            PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(dbPreInboundHeaderEntity);
            preInboundHeaderList.add(preInboundHeader);
        }

        return preInboundHeaderList;
    }

    /**
     * @param warehouseId
     * @param companyCode
     * @param plantId
     * @param languageId
     * @return
     */
    public List<PreInboundHeaderV2> getPreInboundHeaderWithStatusIdV2(String warehouseId, String companyCode, String plantId, String languageId) {
        List<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByWarehouseIdAndCompanyCodeAndPlantIdAndLanguageIdAndStatusIdAndDeletionIndicator(
                        warehouseId, companyCode, plantId, languageId, 24L, 0L);
        if (preInboundHeaderEntity.isEmpty()) {
            throw new BadRequestException("The given PreInboundHeader with StatusID=24 & " +
                    " warehouseId: " + warehouseId +
                    " doesn't exist.");
        }
        List<PreInboundHeaderV2> preInboundHeaderList = new ArrayList<>();
        for (PreInboundHeaderEntityV2 dbPreInboundHeaderEntity : preInboundHeaderEntity) {
            PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(dbPreInboundHeaderEntity);
            preInboundHeaderList.add(preInboundHeader);
        }
        return preInboundHeaderList;
    }

    /**
     * @param warehouseId
     * @return
     */
    public PreInboundHeaderV2 getPreInboundHeaderByWarehouseIdV2(String warehouseId) {
        PreInboundHeaderEntityV2 preInboundHeaderEntity = preInboundHeaderV2Repository.findByWarehouseId(warehouseId);
        if (preInboundHeaderEntity == null) {
            throw new BadRequestException("The given PreInboundHeader ID : " +
                    ", warehouseId: " + warehouseId +
                    " doesn't exist.");
        }

        if (preInboundHeaderEntity != null && preInboundHeaderEntity.getDeletionIndicator() != null
                && preInboundHeaderEntity.getDeletionIndicator() == 0) {
            PreInboundHeaderV2 preInboundHeader = getPreInboundLineItemsV2(preInboundHeaderEntity);
            return preInboundHeader;
        }
        return null;
    }

    /**
     * @param preInboundHeaderEntity
     * @return
     */
    private PreInboundHeaderV2 getPreInboundLineItemsV2(PreInboundHeaderEntityV2 preInboundHeaderEntity) {
        PreInboundHeaderV2 header = new PreInboundHeaderV2();
        BeanUtils.copyProperties(preInboundHeaderEntity, header, CommonUtils.getNullPropertyNames(preInboundHeaderEntity));
        List<PreInboundLineEntityV2> lineEntityList = preInboundLineV2Repository.findByWarehouseIdAndPreInboundNoAndDeletionIndicator(
                preInboundHeaderEntity.getWarehouseId(), preInboundHeaderEntity.getPreInboundNo(), 0L);
        log.info("lineEntityList : " + lineEntityList);

        if (!lineEntityList.isEmpty()) {
            header.setPreInboundLineV2(lineEntityList);
        }
        return header;
    }

    /**
     * @param searchPreInboundHeader
     * @return
     * @throws ParseException
     */
    //Streaming
    public Stream<PreInboundHeaderEntityV2> findPreInboundHeaderV2(SearchPreInboundHeaderV2 searchPreInboundHeader) throws ParseException {
        if (searchPreInboundHeader.getStartCreatedOn() != null && searchPreInboundHeader.getEndCreatedOn() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchPreInboundHeader.getStartCreatedOn(), searchPreInboundHeader.getEndCreatedOn());
            searchPreInboundHeader.setStartCreatedOn(dates[0]);
            searchPreInboundHeader.setEndCreatedOn(dates[1]);
        }

        if (searchPreInboundHeader.getStartRefDocDate() != null && searchPreInboundHeader.getEndRefDocDate() != null) {
            Date[] dates = DateUtils.addTimeToDatesForSearch(searchPreInboundHeader.getStartRefDocDate(), searchPreInboundHeader.getEndRefDocDate());
            searchPreInboundHeader.setStartRefDocDate(dates[0]);
            searchPreInboundHeader.setEndRefDocDate(dates[1]);
        }

        PreInboundHeaderV2Specification spec = new PreInboundHeaderV2Specification(searchPreInboundHeader);
        Stream<PreInboundHeaderEntityV2> results = preInboundHeaderV2Repository.stream(spec, PreInboundHeaderEntityV2.class);
//		log.info("results: " + results);
        return results;
    }

    /**
     * createPreInboundHeader
     *
     * @param newPreInboundHeader
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public PreInboundHeaderEntityV2 createPreInboundHeaderV2(PreInboundHeaderV2 newPreInboundHeader, String loginUserID)
            throws IllegalAccessException, InvocationTargetException, ParseException {

        PreInboundHeaderEntityV2 dbPreInboundHeader = new PreInboundHeaderEntityV2();
        BeanUtils.copyProperties(newPreInboundHeader, dbPreInboundHeader, CommonUtils.getNullPropertyNames(newPreInboundHeader));

        // Fetch WH_ID value from INTEGRATIONINBOUND table and insert
        //	1. If WH_ID value is null in INTEGRATIONINBOUND table , insert a Harcoded value""110"""
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
        Warehouse dbWarehouse = idmasterService.getWarehouse(newPreInboundHeader.getWarehouseId(),
                newPreInboundHeader.getCompanyCode(),
                newPreInboundHeader.getPlantId(),
                newPreInboundHeader.getLanguageId(),
                authTokenForIDMasterService.getAccess_token());

        dbPreInboundHeader.setWarehouseId(dbWarehouse.getWarehouseId());
        dbPreInboundHeader.setLanguageId(dbWarehouse.getLanguageId());        // LANG_ID
        dbPreInboundHeader.setCompanyCode(dbWarehouse.getCompanyCode());    // C_ID
        dbPreInboundHeader.setPlantId(dbWarehouse.getPlantId());            // PLANT_ID
        dbPreInboundHeader.setDeletionIndicator(0L);
        dbPreInboundHeader.setCreatedBy(loginUserID);
        dbPreInboundHeader.setUpdatedBy(loginUserID);
        dbPreInboundHeader.setCreatedOn(new Date());
        dbPreInboundHeader.setUpdatedOn(new Date());
        return preInboundHeaderV2Repository.save(dbPreInboundHeader);
    }

    /**
     * @param preInboundNo
     * @param warehouseId
     * @param updatePreInboundHeader
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public PreInboundHeaderV2 updatePreInboundHeaderV2(String companyCode, String plantId, String languageId,
                                                       String preInboundNo, String warehouseId,
                                                       PreInboundHeaderV2 updatePreInboundHeader, String loginUserID)
            throws IllegalAccessException, InvocationTargetException, ParseException {
        Optional<PreInboundHeaderEntityV2> preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByCompanyCodeAndPlantIdAndLanguageIdAndPreInboundNoAndWarehouseIdAndDeletionIndicator(
                        companyCode, plantId, languageId, preInboundNo, warehouseId, 0L);
        PreInboundHeaderEntityV2 dbEntity = null;
        if(!preInboundHeaderEntity.isEmpty()) {
            dbEntity = preInboundHeaderEntity.get();
            if (updatePreInboundHeader.getStatusId() == null) {
                dbEntity.setStatusId(7L); // Hardcoded as 7 during update
            }
            dbEntity.setUpdatedBy(loginUserID);
            dbEntity.setUpdatedOn(new Date());
            dbEntity = preInboundHeaderV2Repository.save(dbEntity);
        }
        List<PreInboundLineEntityV2> updatedPreInboundLineList = new ArrayList<>();
        for (PreInboundLineEntityV2 updatePreInboundLine : updatePreInboundHeader.getPreInboundLineV2()) {
            // Get Lines items from DB
//            PreInboundLineEntityV2 updatePreInboundLine = new PreInboundLineEntityV2();
//            BeanUtils.copyProperties(lineItem, updatePreInboundLine, CommonUtils.getNullPropertyNames(lineItem));

            // CONT_NO value entered in PREINBOUNDHEADER
            updatePreInboundLine.setContainerNo(dbEntity.getContainerNo());
            if (updatePreInboundHeader.getStatusId() == null) {
                updatePreInboundLine.setStatusId(7L); // Hardcoded as 7 during update
                statusDescription = stagingLineV2Repository.getStatusDescription(7L, languageId);
                updatePreInboundLine.setStatusDescription(statusDescription);
            }

            PreInboundLineEntityV2 updatedLineEntity = preInboundLineService.updatePreInboundLineV2(companyCode, plantId, languageId, preInboundNo, warehouseId,
                    updatePreInboundLine.getRefDocNumber(), updatePreInboundLine.getLineNo(), updatePreInboundLine.getItemCode(),
                    updatePreInboundLine, loginUserID);
//            lineItem = copyLineEntityToBean(updatedLineEntity);
            updatedPreInboundLineList.add(updatedLineEntity);
        }

        PreInboundHeaderV2 dbPreInboundHeader = copyHeaderEntityToBean(dbEntity);
        dbPreInboundHeader.setPreInboundLineV2(updatedPreInboundLineList);
        return dbPreInboundHeader;
    }

    /**
     * @param preInboundNo
     * @param warehousId
     * @param statusId
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public PreInboundHeaderV2 updatePreInboundHeaderV2(String companyCode, String plantId, String languageId,
                                                       String preInboundNo, String warehousId, String refDocNumner, Long statusId, String loginUserID)
            throws IllegalAccessException, InvocationTargetException, ParseException {
        PreInboundHeaderV2 dbPreInboundHeader = getPreInboundHeaderV2(companyCode, plantId, languageId, warehousId, preInboundNo, refDocNumner);
        PreInboundHeaderEntityV2 dbEntity = copyBeanToHeaderEntity(dbPreInboundHeader);
        dbEntity.setStatusId(statusId);
        statusDescription = stagingLineV2Repository.getStatusDescription(statusId, languageId);
        dbEntity.setStatusDescription(statusDescription);
        dbEntity.setUpdatedBy(loginUserID);
        dbEntity.setUpdatedOn(new Date());
        dbEntity = preInboundHeaderV2Repository.save(dbEntity);
        dbPreInboundHeader = copyHeaderEntityToBean(dbEntity);
        return dbPreInboundHeader;
    }

    /**
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param preInboundNo
     * @param warehousId
     * @param loginUserID
     */
    public void deletePreInboundHeaderV2(String companyCode, String plantId, String languageId,
                                         String preInboundNo, String warehousId, String loginUserID) throws ParseException {
        PreInboundHeaderV2 preInboundHeader = getPreInboundHeaderV2(preInboundNo, warehousId, companyCode, plantId, languageId);
        PreInboundHeaderEntityV2 dbEntity = copyBeanToHeaderEntity(preInboundHeader);
        if (dbEntity != null) {
            dbEntity.setDeletionIndicator(1L);
            dbEntity.setUpdatedBy(loginUserID);
            dbEntity.setUpdatedOn(new Date());
            preInboundHeaderV2Repository.save(dbEntity);
        } else {
            throw new EntityNotFoundException("Error in deleting Id: " + preInboundNo);
        }
    }

    /**
     * @param refDocNumber order_no
     * @param inboundIntegrationHeader inbound_header
     * @return
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     */
    @Transactional(rollbackFor = {Exception.class, Throwable.class})
    @Retryable(value = {SQLException.class, SQLServerException.class, CannotAcquireLockException.class, LockAcquisitionException.class, UnexpectedRollbackException.class}, maxAttempts = 3, backoff = @Backoff(delay = 5000))
    public InboundHeaderV2 processInboundReceivedV2(String refDocNumber, InboundIntegrationHeader inboundIntegrationHeader)
            throws IllegalAccessException, InvocationTargetException, BadRequestException,
            SQLException, SQLServerException, CannotAcquireLockException, LockAcquisitionException, Exception {
        try {
            log.info("Inbound Process Initiated ------> " + refDocNumber + ", " + inboundIntegrationHeader.getInboundOrderTypeId());
            Optional<PreInboundHeaderEntityV2> orderProcessedStatus = preInboundHeaderV2Repository.
                    findByRefDocNumberAndInboundOrderTypeIdAndDeletionIndicator(refDocNumber, inboundIntegrationHeader.getInboundOrderTypeId(), 0L);
            if (!orderProcessedStatus.isEmpty()) {
                throw new BadRequestException("Order :" + refDocNumber + " already processed. Reprocessing can't be allowed.");
            }

            String warehouseId = inboundIntegrationHeader.getWarehouseID();
            log.info("warehouseId : " + warehouseId);

            // validate the ITM_CODE result is Not Null
            AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
            log.info("authTokenForMastersService : " + authTokenForMastersService);
            InboundOrderV2 inboundOrder = inboundOrderV2Repository.findByRefDocumentNoAndInboundOrderTypeId(refDocNumber, inboundIntegrationHeader.getInboundOrderTypeId());
            log.info("inboundOrder : " + inboundOrder);

            com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse = null;
            try {
                Optional<com.tekclover.wms.api.transaction.model.warehouse.Warehouse> optWarehouse =
                        warehouseRepository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndDeletionIndicator(
                                inboundOrder.getCompanyCode(),
                                inboundOrder.getBranchCode(),
                                "EN",
                                0L
                        );
                log.info("dbWarehouse : " + optWarehouse);

                if (optWarehouse != null && optWarehouse.isEmpty()) {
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
            for (InboundIntegrationLine inboundIntegrationLine : inboundIntegrationHeader.getInboundIntegrationLine()) {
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
                    ImBasicData1 createdImBasicData1 =
                            mastersService.createImBasicData1V2(imBasicData1, "MW_AMS", authTokenForMastersService.getAccess_token());
                    log.info("ImBasicData1 created: " + createdImBasicData1);
                }
            }

            /* -------------------------------PreInboundLine Creation Process-------------------------------------------------*/
            List<PreInboundLineEntityV2> preInboundLineListV2 = new ArrayList<>();
            for (InboundIntegrationLine inboundIntegrationLine : inboundIntegrationHeader.getInboundIntegrationLine()) {
                preInboundLineListV2.add(createPreInboundLineV2(warehouse, preInboundNo, inboundIntegrationHeader, inboundIntegrationLine));
            }
            log.info("PreInboundLine List Size is {} ", preInboundLineListV2.size());

            /*------------------PreInboundHeader Creation Process-----------------------------*/
            PreInboundHeaderEntityV2 preInboundHeaderV2 = createPreInboundHeaderV2(warehouse, preInboundNo, inboundIntegrationHeader);
            log.info("PreInboundHeader Process Completed RefDocNo is -----> " + preInboundHeaderV2.getRefDocNumber());

            /*------------------InboundHeader Creation Process----------------------------*/
            InboundHeaderV2 inboundHeader = createInboundHeaderProcess(preInboundHeaderV2, preInboundLineListV2);
            log.info("InboundHeader Process Completed RefDocNo is -----> " + preInboundHeaderV2.getRefDocNumber());

            /*------------------InboundLine Creation Process----------------------------*/
            List<InboundLineV2> createdInboundLineList = createInboundLineProcess(preInboundLineListV2, preInboundHeaderV2);
            log.info("InboundLine Process Completed RefDocNo is -----> {}, Size is {} ", preInboundHeaderV2.getRefDocNumber(), createdInboundLineList.size());

            /*------------------StagingHeader Creation Process----------------------------*/
            StagingHeaderV2 stagingHeader = createStagingHeader(preInboundHeaderV2, inboundHeader.getCreatedBy());
            log.info("StagingHeader Process Completed RefDocNo is -----> " + stagingHeader.getRefDocNumber());

            /*------------------StagingLine Creation Process----------------------------*/
            List<StagingLineEntityV2> stagingLines =
                    stagingLineService.createStagingLineV2(preInboundLineListV2, stagingHeader.getStagingNo(), stagingHeader.getWarehouseId(),
                            stagingHeader.getCompanyCode(), stagingHeader.getPlantId(), stagingHeader.getLanguageId(),
                            inboundHeader.getCreatedBy());
            log.info("StagingLine Process Completed RefDocNo is -----> {}, Size is {} ", preInboundHeaderV2.getRefDocNumber(), stagingLines.size());

            /*------------------GrHeader Creation Process----------------------------*/
            GrHeaderV2 grHeader = stagingLineService.createGrHeaderProcess(stagingHeader, stagingLines.get(0));
            log.info("GrHeader Process Completed RefDocNo is -----> " + grHeader.getRefDocNumber());

            log.info("All Order Saved Process Started -----------------> ");
            orderCreationProcess(preInboundHeaderV2, inboundHeader, stagingHeader, grHeader, preInboundLineListV2, createdInboundLineList, stagingLines);
            log.info("All Order Saved Process Completed -----------------> ");

            log.info("Staging Line Inventory Qty Update Started ------------------------------->");
            stagingLineService.updateStagingLineInOrderProcess(grHeader.getCompanyCode(), grHeader.getPlantId(), grHeader.getLanguageId(), warehouseId, refDocNumber, preInboundNo);

//            if (grHeader.getInboundOrderTypeId() == 5) {  //Direct Stock Receipt Condition
//                stagingLineService.createGrLine(grHeader);
//            }
            return inboundHeader;
        } catch (Exception e) {
            e.printStackTrace();
            throw new BadRequestException("Inbound Order Processing Bad Request Exception : " + e);
        }
    }

    /**
     *
     * @param preInboundHeader preInboundHeader
     * @param inboundHeader InboundHeader
     * @param stagingHeader StagingHeader
     * @param preInboundLine preInboundLine
     * @param inboundLine InboundLine
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    void orderCreationProcess(PreInboundHeaderEntityV2 preInboundHeader, InboundHeaderV2 inboundHeader, StagingHeaderV2 stagingHeader, GrHeaderV2 grHeaderV2,
                              List<PreInboundLineEntityV2> preInboundLine, List<InboundLineV2> inboundLine, List<StagingLineEntityV2> stagingLine) {

        if (preInboundHeader != null) {
            preInboundHeaderV2Repository.save(preInboundHeader);
            log.info("PreInboundHeader Saved Successfully -------------------->");
        }
        if (inboundHeader != null) {
            inboundHeaderV2Repository.save(inboundHeader);
            log.info("InboundHeader Saved Successfully -------------------->");
        }
        if (stagingHeader != null) {
            stagingHeaderV2Repository.save(stagingHeader);
            log.info("StagingHeader Saved Successfully -------------------->");
        }
        if (grHeaderV2 != null) {
            grHeaderV2Repository.save(grHeaderV2);
            log.info("StagingHeader Saved Successfully -------------------->");
        }
        if (!preInboundLine.isEmpty()) {
            preInboundLineV2Repository.saveAll(preInboundLine);
            log.info("PreInboundLine Saved Successfully Size is -----------> {}", preInboundLine.size());
        }
        if (!inboundLine.isEmpty()) {
            inboundLineV2Repository.saveAll(inboundLine);
            log.info("InboundLine Saved Successfully Size is -----------> {}", inboundLine.size());
        }
        if (!stagingLine.isEmpty()) {
            stagingLineV2Repository.saveAll(stagingLine);
            log.info("StagingLine Saved Successfully Size is -----------> {}", stagingLine.size());
        }
    }
    /**
     * @param warehouse
     * @param preInboundNo
     * @param inboundIntegrationHeader
     * @param bomLine
     * @param inboundIntegrationLine
     * @return
     * @throws ParseException
     */
    private PreInboundLineEntityV2 createPreInboundLineBOMBasedV2(com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse,
                                                                  String preInboundNo,
                                                                  InboundIntegrationHeader inboundIntegrationHeader,
                                                                  BomLine bomLine,
                                                                  InboundIntegrationLine inboundIntegrationLine) throws ParseException {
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
        preInboundLine.setLineNo(Long.valueOf(inboundIntegrationLine.getLineReference()));

        // ITM_CODE
        preInboundLine.setItemCode(bomLine.getChildItemCode());

        // ITEM_TEXT - Pass CHL_ITM_CODE as ITM_CODE in IMBASICDATA1 table and fetch ITEM_TEXT and insert
        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        ImBasicData1 imBasicData1 =
                mastersService.getImBasicData1ByItemCode(inboundIntegrationLine.getItemCode(), warehouse.getLanguageId(),
                        warehouse.getCompanyCodeId(), warehouse.getPlantId(), warehouse.getWarehouseId(), inboundIntegrationLine.getUom(),
                        authTokenForMastersService.getAccess_token());
        preInboundLine.setItemDescription(imBasicData1.getDescription());

        // MFR
        preInboundLine.setManufacturerPartNo(imBasicData1.getManufacturerPartNo());

        // ORD_QTY
        double orderQuantity = inboundIntegrationLine.getOrderedQty() * bomLine.getChildItemQuantity();
        preInboundLine.setOrderQty(orderQuantity);

        // ORD_UOM
        preInboundLine.setOrderUom(inboundIntegrationLine.getUom());

        // EA_DATE
        preInboundLine.setExpectedArrivalDate(inboundIntegrationLine.getExpectedDate());

        // STCK_TYP_ID
        preInboundLine.setStockTypeId(1L);

        // SP_ST_IND_ID
        preInboundLine.setSpecialStockIndicatorId(1L);

        // STATUS_ID
        preInboundLine.setStatusId(6L);

        statusDescription = stagingLineV2Repository.getStatusDescription(6L, warehouse.getLanguageId());
        preInboundLine.setStatusDescription(statusDescription);

        IDescriptionProjection description = stagingLineV2Repository.getDescription(warehouse.getCompanyCodeId(),
                warehouse.getLanguageId(),
                warehouse.getPlantId(),
                warehouse.getWarehouseId());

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
        preInboundLine.setManufacturerFullName(inboundIntegrationLine.getManufacturerFullName());
        preInboundLine.setReferenceDocumentType(inboundIntegrationHeader.getRefDocumentType());

        preInboundLine.setBranchCode(inboundIntegrationLine.getBranchCode());
        preInboundLine.setTransferOrderNo(inboundIntegrationLine.getTransferOrderNo());
        preInboundLine.setIsCompleted(inboundIntegrationLine.getIsCompleted());
        preInboundLine.setBusinessPartnerCode(inboundIntegrationLine.getSupplierCode());

        // REF_FIELD_1
        preInboundLine.setReferenceField1("CHILD ITEM");

        // REF_FIELD_2
        preInboundLine.setReferenceField2("BOM ITEM");

        // REF_FIELD_4
        preInboundLine.setReferenceField4(inboundIntegrationLine.getSalesOrderReference());

        preInboundLine.setDeletionIndicator(0L);
        preInboundLine.setCreatedBy("MW_AMS");
        preInboundLine.setCreatedOn(new Date());
        return preInboundLine;
    }
    /**
     * @param warehouse
     * @param preInboundNo
     * @param inboundIntegrationHeader
     * @param inboundIntegrationLine
     * @return
     * @throws ParseException
     */
    private PreInboundLineEntityV2 createPreInboundLineV2(com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse,
                                                          String preInboundNo,
                                                          InboundIntegrationHeader inboundIntegrationHeader,
                                                          InboundIntegrationLine inboundIntegrationLine) throws ParseException {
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

        // ITEM_TEXT - Pass CHL_ITM_CODE as ITM_CODE in IMBASICDATA1 table and fetch ITEM_TEXT and insert
//        AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
        ImBasicData1 imBasicData1 =
                imBasicData1Repository.findByLanguageIdAndCompanyCodeIdAndPlantIdAndWarehouseIdAndItemCodeAndManufacturerPartNoAndDeletionIndicator(
                        warehouse.getLanguageId(),
                        warehouse.getCompanyCodeId(),
                        warehouse.getPlantId(),
                        warehouse.getWarehouseId(),
                        inboundIntegrationLine.getItemCode(),
                        inboundIntegrationLine.getManufacturerName(),
                        0L);
        preInboundLine.setItemDescription(imBasicData1.getDescription());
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
        statusDescription = stagingLineV2Repository.getStatusDescription(14L, warehouse.getLanguageId());
        preInboundLine.setStatusDescription(statusDescription);
        IDescriptionProjection description = stagingLineV2Repository.getDescription(warehouse.getCompanyCodeId(),
                warehouse.getLanguageId(),
                warehouse.getPlantId(),
                warehouse.getWarehouseId());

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
     * @param warehouse
     * @param preInboundNo
     * @param inboundIntegrationHeader
     * @return
     */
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
        statusDescription = stagingLineV2Repository.getStatusDescription(5L, warehouse.getLanguageId());
        preInboundHeader.setStatusDescription(statusDescription);

        IDescriptionProjection description = stagingLineV2Repository.getDescription(warehouse.getCompanyCodeId(),
                warehouse.getLanguageId(),
                warehouse.getPlantId(),
                warehouse.getWarehouseId());
        preInboundHeader.setCompanyDescription(description.getCompanyDesc());
        preInboundHeader.setPlantDescription(description.getPlantDesc());
        preInboundHeader.setWarehouseDescription(description.getWarehouseDesc());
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
     * @param preInboundHeader
     * @param preInboundLine
     * @return
     */
    private InboundHeaderV2 createInboundHeaderProcess(PreInboundHeaderEntityV2 preInboundHeader, List<PreInboundLineEntityV2> preInboundLine) {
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
        inboundHeader.setCountOfOrderLines((long) preInboundLine.size());       //count of lines
        inboundHeader.setDeletionIndicator(0L);
        inboundHeader.setCreatedBy(preInboundHeader.getCreatedBy());
        inboundHeader.setCreatedOn(preInboundHeader.getCreatedOn());
        return inboundHeader;
    }

        /*
         * Inbound Line Table Insert
         */
    public List<InboundLineV2> createInboundLineProcess(List<PreInboundLineEntityV2> preInboundLineList, PreInboundHeaderEntityV2 preInboundHeader) {
        List<InboundLineV2> toBeCreatedInboundLineList = new ArrayList<>();
        for (PreInboundLineEntityV2 createdPreInboundLine : preInboundLineList) {
            InboundLineV2 inboundLine = new InboundLineV2();
            BeanUtils.copyProperties(createdPreInboundLine, inboundLine, CommonUtils.getNullPropertyNames(createdPreInboundLine));

            inboundLine.setOrderQty(createdPreInboundLine.getOrderQty());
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

            inboundLine.setDeletionIndicator(0L);
            inboundLine.setCreatedBy(preInboundHeader.getCreatedBy());
            inboundLine.setCreatedOn(preInboundHeader.getCreatedOn());
            toBeCreatedInboundLineList.add(inboundLine);
        }
        return toBeCreatedInboundLineList;
    }



    /**
     * @param inputPreInboundLines
     * @param loginUserID
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public StagingHeaderV2 processASNV2(List<PreInboundLineEntityV2> inputPreInboundLines, String loginUserID)
            throws IllegalAccessException, InvocationTargetException {
        boolean isPreInboundHeaderUpdated = false;
        boolean isPreInboundLineUpdated = false;

        // Update PREINBOUNDHEADER and PREINBOUNDLINE table with STATUS_ID = 05 and update the other fields from UI
        // PREINBOUNDLINE Update
        String preInboundNo = null;
        String containerNo = null;
        String warehouseId = null;
        String companyCode = null;
        String plantId = null;
        String languageId = null;
        for (PreInboundLineEntityV2 objUpdatePreInboundLine : inputPreInboundLines) {
            objUpdatePreInboundLine.setStatusId(5L);
            statusDescription = stagingLineV2Repository.getStatusDescription(5L, objUpdatePreInboundLine.getLanguageId());
            objUpdatePreInboundLine.setStatusDescription(statusDescription);
            objUpdatePreInboundLine.setUpdatedBy(loginUserID);
            objUpdatePreInboundLine.setUpdatedOn(new Date());
            PreInboundLineEntityV2 updatedPreInboundLine = preInboundLineV2Repository.save(objUpdatePreInboundLine);
            log.info("preInboundLine updated: " + updatedPreInboundLine);
            if (updatedPreInboundLine != null) {
                isPreInboundLineUpdated = true;
                preInboundNo = updatedPreInboundLine.getPreInboundNo();
                containerNo = updatedPreInboundLine.getContainerNo();
                warehouseId = updatedPreInboundLine.getWarehouseId();
                companyCode = updatedPreInboundLine.getCompanyCode();
                plantId = updatedPreInboundLine.getPlantId();
                languageId = updatedPreInboundLine.getLanguageId();
            }
        }

        // PREINBOUNDHEADER Update
        // PreInboundHeaderV2 preInboundHeader = getPreInboundHeaderV2(preInboundNo, warehouseId);
           PreInboundHeaderV2 preInboundHeader = getPreInboundHeaderV2(preInboundNo, warehouseId, companyCode, plantId, languageId);
        log.info("preInboundHeader---found-------> : " + preInboundHeader);

        PreInboundHeaderEntityV2 preInboundHeaderEntity = copyBeanToHeaderEntity(preInboundHeader);
        preInboundHeaderEntity.setContainerNo(containerNo);
        preInboundHeaderEntity.setStatusId(5L);
        statusDescription = stagingLineV2Repository.getStatusDescription(5L, preInboundHeader.getLanguageId());
        preInboundHeaderEntity.setStatusDescription(statusDescription);
        PreInboundHeaderEntity updatedPreInboundHeaderEntity = preInboundHeaderV2Repository.save(preInboundHeaderEntity);
        log.info("updatedPreInboundHeaderEntity---@------> : " + updatedPreInboundHeaderEntity);
        if (updatedPreInboundHeaderEntity != null) {
            isPreInboundHeaderUpdated = true;
        }

        // Update INBOUNDHEADER and INBOUNDLINE table
        if (isPreInboundHeaderUpdated && isPreInboundLineUpdated) {

            Optional<InboundHeaderV2> optInboundHeader =
                    inboundHeaderV2Repository.findByWarehouseIdAndRefDocNumberAndPreInboundNoAndDeletionIndicator(
                            warehouseId, preInboundHeader.getRefDocNumber(), preInboundHeader.getPreInboundNo(), 0L);
            if(optInboundHeader.isPresent()) {
                log.info("optInboundHeader : " + optInboundHeader.get());
                InboundHeaderV2 updateInboundHeader = optInboundHeader.get();
                updateInboundHeader.setContainerNo(containerNo);
                updateInboundHeader.setStatusId(5L);
                statusDescription = stagingLineV2Repository.getStatusDescription(5L, updateInboundHeader.getLanguageId());
                updateInboundHeader.setStatusDescription(statusDescription);
                inboundHeaderV2Repository.saveAndFlush(updateInboundHeader);
            }
//            InboundHeaderV2 updateInboundHeader = new InboundHeaderV2();
//            updateInboundHeader.setContainerNo(containerNo);
//            updateInboundHeader.setStatusId(5L);
//            statusDescription = stagingLineV2Repository.getStatusDescription(5L, preInboundHeader.getLanguageId());
//            updateInboundHeader.setStatusDescription(statusDescription);
//            // warehouseId, refDocNumber, preInboundNo, loginUserID, updateInboundHeader
//            InboundHeaderV2 updatedInboundHeader =
//                    inboundHeaderService.updateInboundHeaderV2(preInboundHeader.getWarehouseId(), preInboundHeader.getRefDocNumber(),
//                            preInboundNo, loginUserID, updateInboundHeader);
//            log.info("updatedInboundHeader : " + updatedInboundHeader);

            // INBOUNDLINE table update
            for (PreInboundLineEntityV2 dbPreInboundLine : inputPreInboundLines) {
                InboundLineV2 inboundLine = inboundLineService.getInboundLineV2(preInboundHeader.getCompanyCode(),
                        preInboundHeader.getPlantId(), preInboundHeader.getLanguageId(),
                        preInboundHeader.getWarehouseId(), preInboundHeader.getRefDocNumber(),
                        preInboundNo, dbPreInboundLine.getLineNo(), dbPreInboundLine.getItemCode());
                inboundLine.setContainerNo(dbPreInboundLine.getContainerNo());
                inboundLine.setInvoiceNo(dbPreInboundLine.getInvoiceNo());
                inboundLine.setStatusId(5L);
                statusDescription = stagingLineV2Repository.getStatusDescription(5L, preInboundHeader.getLanguageId());
                inboundLine.setStatusDescription(statusDescription);
                // warehouseId, refDocNumber, preInboundNo, lineNo, itemCode, loginUserID, updateInboundLine
                InboundLineV2 updatedInboundLine = inboundLineV2Repository.save(inboundLine);
                log.info("updatedInboundLine updated: " + updatedInboundLine);
            }
        }

        StagingHeaderV2 stagingHeader = new StagingHeaderV2();
        BeanUtils.copyProperties(preInboundHeader, stagingHeader, CommonUtils.getNullPropertyNames(preInboundHeader));

        // STG_NO
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();

        long NUMBER_RANGE_CODE = 3;
        WAREHOUSEID_NUMBERRANGE = preInboundHeader.getWarehouseId();
        String nextRangeNumber = getNextRangeNumber(NUMBER_RANGE_CODE,
                preInboundHeader.getCompanyCode(), preInboundHeader.getPlantId(), preInboundHeader.getLanguageId(), WAREHOUSEID_NUMBERRANGE,
                authTokenForIDMasterService.getAccess_token());
        stagingHeader.setStagingNo(nextRangeNumber);

        // GR_MTD
        stagingHeader.setGrMtd("INTEGRATION");

        // STATUS_ID
        stagingHeader.setStatusId(12L);
        statusDescription = stagingLineV2Repository.getStatusDescription(12L, preInboundHeader.getLanguageId());
        stagingHeader.setStatusDescription(statusDescription);
        IDescriptionProjection description = stagingLineV2Repository.getDescription(preInboundHeader.getCompanyCode(),
                preInboundHeader.getLanguageId(),
                preInboundHeader.getPlantId(),
                warehouseId);

        stagingHeader.setCompanyDescription(description.getCompanyDesc());
        stagingHeader.setPlantDescription(description.getPlantDesc());
        stagingHeader.setWarehouseDescription(description.getWarehouseDesc());

        stagingHeader.setContainerNo(preInboundHeader.getContainerNo());
        stagingHeader.setMiddlewareId(preInboundHeader.getMiddlewareId());
        stagingHeader.setMiddlewareTable(preInboundHeader.getMiddlewareTable());
        stagingHeader.setReferenceDocumentType(preInboundHeader.getReferenceDocumentType());
        stagingHeader.setManufacturerFullName(preInboundHeader.getManufacturerFullName());

        stagingHeader.setTransferOrderDate(preInboundHeader.getTransferOrderDate());
        stagingHeader.setSourceBranchCode(preInboundHeader.getSourceBranchCode());
        stagingHeader.setSourceCompanyCode(preInboundHeader.getSourceCompanyCode());
        stagingHeader.setIsCompleted(preInboundHeader.getIsCompleted());
        stagingHeader.setIsCancelled(preInboundHeader.getIsCancelled());
        stagingHeader.setMUpdatedOn(preInboundHeader.getMUpdatedOn());

        stagingHeader.setCreatedBy(preInboundHeader.getCreatedBy());
        stagingHeader.setCreatedOn(preInboundHeader.getCreatedOn());
        return stagingHeaderV2Repository.save(stagingHeader);
    }

    /**
     * To avoid Deadlock
     * @param preInboundHeader
     * @param loginUserID
     * @return
     */
    public StagingHeaderV2 createStagingHeader(PreInboundHeaderEntityV2 preInboundHeader, String loginUserID) {

        StagingHeaderV2 stagingHeader = new StagingHeaderV2();
        BeanUtils.copyProperties(preInboundHeader, stagingHeader, CommonUtils.getNullPropertyNames(preInboundHeader));

        // STG_NO
        AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();

        long NUMBER_RANGE_CODE = 3;
        WAREHOUSEID_NUMBERRANGE = preInboundHeader.getWarehouseId();
        String nextRangeNumber = getNextRangeNumber(NUMBER_RANGE_CODE,
                preInboundHeader.getCompanyCode(), preInboundHeader.getPlantId(), preInboundHeader.getLanguageId(), WAREHOUSEID_NUMBERRANGE,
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

    /**
     * @param refDocNumber
     */
    public void updateASNV2(String refDocNumber) {
        List<PreInboundHeader> preInboundHeaders = getPreInboundHeaders();
        List<PreInboundHeaderEntity> preInboundHeadersEntityList = createEntityList(preInboundHeaders);
        preInboundHeaders.forEach(preibheaders -> preibheaders.setReferenceField1(refDocNumber));
        preInboundHeaderRepository.saveAll(preInboundHeadersEntityList);
    }

    /**
     * @return
     */
    private String getPreInboundNo(String warehouseId, String companyCodeId, String plantId, String languageId) {
        /*
         * Pass WH_ID - User logged in WH_ID and NUM_RAN_CODE = 2 values in NUMBERRANGE table and
         * fetch NUM_RAN_CURRENT value of FISCALYEAR = CURRENT YEAR and add +1and then
         * update in PREINBOUNDHEADER table
         */
        try {
            AuthToken authTokenForIDMasterService = authTokenService.getIDMasterServiceAuthToken();
            String nextRangeNumber = getNextRangeNumber(2L, companyCodeId, plantId, languageId, warehouseId, authTokenForIDMasterService.getAccess_token());
            return nextRangeNumber;
        } catch (Exception e) {
            throw new BadRequestException("Error on Number generation." + e.toString());
        }
    }

    /**
     * @param createdPreInboundHeader
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public InboundIntegrationLog createInboundIntegrationLogV2(PreInboundHeaderEntityV2 createdPreInboundHeader)
            throws IllegalAccessException, InvocationTargetException, ParseException {
        InboundIntegrationLog dbInboundIntegrationLog = new InboundIntegrationLog();
        dbInboundIntegrationLog.setLanguageId("EN");
        dbInboundIntegrationLog.setCompanyCodeId(createdPreInboundHeader.getCompanyCode());
        dbInboundIntegrationLog.setPlantId(createdPreInboundHeader.getPlantId());
        dbInboundIntegrationLog.setWarehouseId(createdPreInboundHeader.getWarehouseId());
        dbInboundIntegrationLog.setIntegrationLogNumber(createdPreInboundHeader.getPreInboundNo());
        dbInboundIntegrationLog.setRefDocNumber(createdPreInboundHeader.getRefDocNumber());
        dbInboundIntegrationLog.setOrderReceiptDate(createdPreInboundHeader.getCreatedOn());
        dbInboundIntegrationLog.setIntegrationStatus("SUCCESS");
        dbInboundIntegrationLog.setOrderReceiptDate(createdPreInboundHeader.getCreatedOn());
        dbInboundIntegrationLog.setDeletionIndicator(0L);
        dbInboundIntegrationLog.setCreatedBy(createdPreInboundHeader.getCreatedBy());
        dbInboundIntegrationLog.setCreatedOn(new Date());
        dbInboundIntegrationLog = inboundIntegrationLogRepository.save(dbInboundIntegrationLog);
        log.info("dbInboundIntegrationLog : " + dbInboundIntegrationLog);
        return dbInboundIntegrationLog;
    }

    /**
     * @param preInboundHeaderEntity
     * @return
     */
    private PreInboundHeaderV2 copyHeaderEntityToBean(PreInboundHeaderEntityV2 preInboundHeaderEntity) {
        PreInboundHeaderV2 preInboundHeader = new PreInboundHeaderV2();
        BeanUtils.copyProperties(preInboundHeaderEntity, preInboundHeader, CommonUtils.getNullPropertyNames(preInboundHeaderEntity));
        return preInboundHeader;
    }

    /**
     * @param preInboundHeader
     * @return
     */
    private PreInboundHeaderEntityV2 copyBeanToHeaderEntity(PreInboundHeaderV2 preInboundHeader) {
        PreInboundHeaderEntityV2 preInboundHeaderEntity = new PreInboundHeaderEntityV2();
        BeanUtils.copyProperties(preInboundHeader, preInboundHeaderEntity, CommonUtils.getNullPropertyNames(preInboundHeader));
        return preInboundHeaderEntity;
    }

    /**
     * @param companyCode
     * @param branchCode
     * @return
     */
    private com.tekclover.wms.api.transaction.model.warehouse.Warehouse getWarehouse(String companyCode, String branchCode) {
        Optional<com.tekclover.wms.api.transaction.model.warehouse.Warehouse> optWarehouse =
                warehouseRepository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndDeletionIndicator(
                        companyCode, branchCode, "EN", 0L);
        if (optWarehouse.isEmpty()) {
            log.info("dbWarehouse not found for companyCode & branchCode: " + companyCode + "," + branchCode);
            return null;
        }

        return optWarehouse.get();
    }

    /**
     *
     * @param inbound
     * @param errorDesc
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public InboundIntegrationLog createInboundIntegrationLogV2(InboundIntegrationHeader inbound, String errorDesc)
            throws IllegalAccessException, InvocationTargetException {
        com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse =
                getWarehouse(inbound.getCompanyCode(), inbound.getBranchCode());
        if (warehouse == null) {
            throw new BadRequestException("Warehouse not found : " + inbound.getWarehouseID());
        }
        InboundIntegrationLog dbInboundIntegrationLog = new InboundIntegrationLog();
        dbInboundIntegrationLog.setLanguageId("EN");
        dbInboundIntegrationLog.setCompanyCodeId(warehouse.getCompanyCodeId());
        dbInboundIntegrationLog.setPlantId(warehouse.getPlantId());
        dbInboundIntegrationLog.setWarehouseId(warehouse.getWarehouseId());
        dbInboundIntegrationLog.setIntegrationLogNumber(inbound.getRefDocumentNo());
        dbInboundIntegrationLog.setRefDocNumber(inbound.getRefDocumentNo());
        dbInboundIntegrationLog.setOrderReceiptDate(inbound.getOrderProcessedOn());
        dbInboundIntegrationLog.setIntegrationStatus("FAILED");
        dbInboundIntegrationLog.setOrderReceiptDate(inbound.getOrderProcessedOn());
        dbInboundIntegrationLog.setDeletionIndicator(0L);
        dbInboundIntegrationLog.setCreatedBy("MSD_API");

        dbInboundIntegrationLog.setCreatedOn(new Date());
        dbInboundIntegrationLog = inboundIntegrationLogRepository.save(dbInboundIntegrationLog);
        log.info("dbInboundIntegrationLog : " + dbInboundIntegrationLog);
        return dbInboundIntegrationLog;
    }

    /**
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param loginUserId
     * @return
     */
    // Delete PreInboundHeader
    public PreInboundHeaderEntityV2 deletePreInboundHeader(String companyCode, String plantId, String languageId,
                                                           String warehouseId, String refDocNumber, String preInboundNo, String loginUserId) {
        PreInboundHeaderEntityV2 preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByCompanyCodeAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndPreInboundNoAndDeletionIndicator(
                        companyCode, plantId, languageId, warehouseId, refDocNumber, preInboundNo, 0L);
        log.info("preInboundHeaderEntity - Cancellation: " + preInboundHeaderEntity);
        if(preInboundHeaderEntity != null){
            preInboundHeaderEntity.setDeletionIndicator(1L);
            preInboundHeaderEntity.setUpdatedBy(loginUserId);
            preInboundHeaderV2Repository.save(preInboundHeaderEntity);
            }
        return preInboundHeaderEntity;
    }

    /**
     *
     * @param companyCode
     * @param plantId
     * @param languageId
     * @param warehouseId
     * @param refDocNumber
     * @param preInboundNo
     * @param loginUserId
     * @return
     */
    public PreInboundHeaderEntityV2 cancelPreInboundHeader(String companyCode, String plantId, String languageId, String warehouseId,
                                                           String refDocNumber, String preInboundNo, String loginUserId, String remarks) {
        PreInboundHeaderEntityV2 preInboundHeaderEntity =
                preInboundHeaderV2Repository.findByCompanyCodeAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndPreInboundNoAndDeletionIndicator(
                        companyCode, plantId, languageId, warehouseId, refDocNumber, preInboundNo, 0L);
        log.info("preInboundHeaderEntity - Order Cancellation: " + preInboundHeaderEntity);
        if(preInboundHeaderEntity != null){
            preInboundHeaderEntity.setStatusId(96L);
            statusDescription = stagingLineV2Repository.getStatusDescription(96L, languageId);
            preInboundHeaderEntity.setStatusDescription(statusDescription);
            if(remarks != null) {
                preInboundHeaderEntity.setReferenceField1(remarks);
            }
            preInboundHeaderEntity.setUpdatedBy(loginUserId);
            preInboundHeaderEntity.setUpdatedOn(new Date());
            preInboundHeaderV2Repository.save(preInboundHeaderEntity);
            }
        return preInboundHeaderEntity;
    }

    //=========================================PreInboundHeader_ExceptionLog===========================================
    private void createPreInboundHeaderLog1(String languageId, String companyCode, String plantId, String warehouseId,
                                            String refDocNumber, String preInboundNo, String error) {

        ErrorLog dbErrorLog = new ErrorLog();
        dbErrorLog.setOrderTypeId(refDocNumber);
        dbErrorLog.setOrderDate(new Date());
        dbErrorLog.setLanguageId(languageId);
        dbErrorLog.setCompanyCodeId(companyCode);
        dbErrorLog.setPlantId(plantId);
        dbErrorLog.setWarehouseId(warehouseId);
        dbErrorLog.setRefDocNumber(refDocNumber);
        dbErrorLog.setReferenceField1(preInboundNo);
        dbErrorLog.setErrorMessage(error);
        dbErrorLog.setCreatedBy("MSD_API");
        dbErrorLog.setCreatedOn(new Date());
        exceptionLogRepo.save(dbErrorLog);
    }


    /**
     *
     * @param refDocNumber
     * @param inboundIntegrationHeader
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     * @throws BadRequestException
     * @throws SQLException
     * @throws SQLServerException
     * @throws CannotAcquireLockException
     * @throws LockAcquisitionException
     * @throws Exception
     */
    public InboundHeaderV2 processOrderDirectReceipt(String refDocNumber, InboundIntegrationHeader inboundIntegrationHeader)
            throws IllegalAccessException, InvocationTargetException, BadRequestException,
            SQLException, SQLServerException, CannotAcquireLockException, LockAcquisitionException, Exception {
        try {
            log.info("Inbound Process Initiated ------> " + refDocNumber + ", " + inboundIntegrationHeader.getInboundOrderTypeId());
            Optional<PreInboundHeaderEntityV2> orderProcessedStatus = preInboundHeaderV2Repository.
                    findByRefDocNumberAndInboundOrderTypeIdAndDeletionIndicator(refDocNumber, inboundIntegrationHeader.getInboundOrderTypeId(), 0L);
            if (!orderProcessedStatus.isEmpty()) {
                throw new BadRequestException("Order :" + refDocNumber + " already processed. Reprocessing can't be allowed.");
            }

            String warehouseId = inboundIntegrationHeader.getWarehouseID();
            log.info("warehouseId : " + warehouseId);

            // validate the ITM_CODE result is Not Null
            AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
            log.info("authTokenForMastersService : " + authTokenForMastersService);
            InboundOrderV2 inboundOrder = inboundOrderV2Repository.findByRefDocumentNoAndInboundOrderTypeId(refDocNumber, inboundIntegrationHeader.getInboundOrderTypeId());
            log.info("inboundOrder : " + inboundOrder);

            com.tekclover.wms.api.transaction.model.warehouse.Warehouse warehouse = null;
            try {
                Optional<com.tekclover.wms.api.transaction.model.warehouse.Warehouse> optWarehouse =
                        warehouseRepository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndDeletionIndicator(
                                inboundOrder.getCompanyCode(),
                                inboundOrder.getBranchCode(),
                                "EN",
                                0L
                        );
                log.info("dbWarehouse : " + optWarehouse);

                if (optWarehouse != null && optWarehouse.isEmpty()) {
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
            for (InboundIntegrationLine inboundIntegrationLine : inboundIntegrationHeader.getInboundIntegrationLine()) {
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
                    ImBasicData1 createdImBasicData1 =
                            mastersService.createImBasicData1V2(imBasicData1, "MW_AMS", authTokenForMastersService.getAccess_token());
                    log.info("ImBasicData1 created: " + createdImBasicData1);
                }
            }

            /* -------------------------------PreInboundLine Creation Process-------------------------------------------------*/
            List<PreInboundLineEntityV2> preInboundLineListV2 = new ArrayList<>();
            for (InboundIntegrationLine inboundIntegrationLine : inboundIntegrationHeader.getInboundIntegrationLine()) {
                preInboundLineListV2.add(createPreInboundLineV2(warehouse, preInboundNo, inboundIntegrationHeader, inboundIntegrationLine));
            }
            log.info("PreInboundLine List Size is {} ", preInboundLineListV2.size());

            /*------------------PreInboundHeader Creation Process-----------------------------*/
            PreInboundHeaderEntityV2 preInboundHeaderV2 = createPreInboundHeaderV2(warehouse, preInboundNo, inboundIntegrationHeader);
            log.info("PreInboundHeader Process Completed RefDocNo is -----> " + preInboundHeaderV2.getRefDocNumber());

            /*------------------InboundHeader Creation Process----------------------------*/
            InboundHeaderV2 inboundHeader = createInboundHeaderProcess(preInboundHeaderV2, preInboundLineListV2);
            log.info("InboundHeader Process Completed RefDocNo is -----> " + preInboundHeaderV2.getRefDocNumber());

            /*------------------InboundLine Creation Process----------------------------*/
            List<InboundLineV2> createdInboundLineList = createInboundLineProcessDirectReceipt(preInboundLineListV2, preInboundHeaderV2);
            log.info("InboundLine Process Completed RefDocNo is -----> {}, Size is {} ", preInboundHeaderV2.getRefDocNumber(), createdInboundLineList.size());


            preInboundHeaderV2Repository.save(preInboundHeaderV2);
            preInboundLineV2Repository.saveAll(preInboundLineListV2);
            inboundHeaderV2Repository.save(inboundHeader);
            inboundLineV2Repository.saveAll(createdInboundLineList);
            log.info("PutAwayLine Creation Process -------->Started ");
            createPutAwayLine(createdInboundLineList);

            return inboundHeader;
        } catch (Exception e) {
            e.printStackTrace();
            throw new BadRequestException("Inbound Order Processing Bad Request Exception : " + e);
        }
    }


    /**
     *
     * @param inboundLineList inboundLineList
     */
    public void createPutAwayLine(List<InboundLineV2> inboundLineList) {

        List<PutAwayLineV2> putAwayLineV2List = new ArrayList<>();
        long NUM_RAN_CODE = 5;
        String nextGRHeaderNumber = getNextRangeNumber(NUM_RAN_CODE, inboundLineList.get(0).getCompanyCode(), inboundLineList.get(0).getPlantId(),
                inboundLineList.get(0).getLanguageId(), inboundLineList.get(0).getWarehouseId());
        String nextPuNo = getNextRangeNumber(7L,  inboundLineList.get(0).getCompanyCode(), inboundLineList.get(0).getPlantId(),
                inboundLineList.get(0).getLanguageId(), inboundLineList.get(0).getWarehouseId());
        for(InboundLineV2 inboundLineV2 : inboundLineList) {
            PutAwayLineV2 newPutAway = new PutAwayLineV2();
            newPutAway.setGoodsReceiptNo(nextGRHeaderNumber);
            newPutAway.setPutAwayNumber(nextPuNo);
            BeanUtils.copyProperties(inboundLineV2, newPutAway, CommonUtils.getNullPropertyNames(inboundLineList));
            newPutAway.setConfirmedStorageBin("REC-AL-B2");
            newPutAway.setProposedStorageBin("REC-AL-B2");
            newPutAway.setPutAwayQuantity(inboundLineV2.getOrderQty());
            newPutAway.setPutawayConfirmedQty(inboundLineV2.getOrderQty());
            newPutAway.setCreatedOn(new Date());

            long NUM_RAN_ID = 6;
            String nextRangeNumber = getNextRangeNumber(NUM_RAN_ID, inboundLineV2.getCompanyCode(),
                    inboundLineV2.getPlantId(), inboundLineV2.getLanguageId(), inboundLineV2.getWarehouseId());
            log.info("Barcode Generated ------> " + nextRangeNumber);
            newPutAway.setBarcodeId(nextRangeNumber);

            statusDescription = stagingLineV2Repository.getStatusDescription(24L, inboundLineV2.getLanguageId());

//            inboundLineV2Repository.updateInboundLineStatus(inboundLineV2.getStatusId(), inboundLineV2.getStatusDescription(), inboundLineV2.getCompanyCode(),
//                    inboundLineV2.getPlantId(), inboundLineV2.getLanguageId(), inboundLineV2.getWarehouseId(), inboundLineV2.getRefDocNumber(),
//                    inboundLineV2.getPreInboundNo(), inboundLineV2.getItemCode());
//            log.info("InboundLine Status Updated Successfully ----------------> RefDocNo ---> " + inboundLineV2.getRefDocNumber());

            inboundHeaderV2Repository.updateInboundHeaderStatus(inboundLineV2.getWarehouseId(), inboundLineV2.getCompanyCode(), inboundLineV2.getPlantId(), inboundLineV2.getLanguageId(),
                    inboundLineV2.getRefDocNumber(), 24L, statusDescription, inboundLineV2.getCreatedBy(), new Date());
            log.info("InboundHeader Updated Successfully");

            preInboundHeaderV2Repository.updatePreInboundHeaderEntityStatus(inboundLineV2.getWarehouseId(), inboundLineV2.getCompanyCode(),
                    inboundLineV2.getPlantId(), inboundLineV2.getLanguageId(), inboundLineV2.getRefDocNumber(), 24L, statusDescription);
            log.info("PreInboundHeader Updated Successfully --------------> RefDocNo ---> " + inboundLineV2.getRefDocNumber());
            putAwayLineV2List.add(newPutAway);
        }
        putAwayLineV2Repository.saveAll(putAwayLineV2List);
        log.info("PutAwayLine Saved Values --------->" + putAwayLineV2List);

        log.info("Inventory Creation Process Started ------>");
        updateInventory(putAwayLineV2List);
        log.info("Inventory Creation Process Completed ------>");

    }


    /**
     *
     * @param putAwayLineV2List putAwayLine List
     */
    public void updateInventory(List<PutAwayLineV2> putAwayLineV2List) {

        for (PutAwayLineV2 putAwayLine : putAwayLineV2List) {
            try {
                log.info("-------Create Inventory bin Class Id 1 Initiated-----");
                InventoryV2 inventory = new InventoryV2();
                BeanUtils.copyProperties(putAwayLine, inventory, CommonUtils.getNullPropertyNames(putAwayLine));

                inventory.setCompanyCodeId(putAwayLine.getCompanyCode());
                inventory.setVariantCode(1L); // VAR_ID
                inventory.setVariantSubCode("1"); // VAR_SUB_ID
                inventory.setStorageMethod("1"); // STR_MTD
                inventory.setBatchSerialNumber("1"); // STR_NO
                inventory.setBatchSerialNumber(putAwayLine.getBatchSerialNumber());
                inventory.setStorageBin(putAwayLine.getConfirmedStorageBin());
                inventory.setBarcodeId(putAwayLine.getBarcodeId());
                inventory.setManufacturerName(putAwayLine.getManufacturerName());
                inventory.setManufacturerCode(putAwayLine.getManufacturerName());
                inventory.setReferenceField9(putAwayLine.getManufacturerName());
                inventory.setDescription(putAwayLine.getDescription());
                inventory.setReferenceField8(putAwayLine.getDescription());

                // ST_BIN ---Pass WH_ID/BIN_CL_ID=3 in STORAGEBIN table and fetch ST_BIN value
                // and update
                AuthToken authTokenForMastersService = authTokenService.getMastersServiceAuthToken();
                StorageBinPutAway storageBinPutAway = new StorageBinPutAway();
                storageBinPutAway.setCompanyCodeId(putAwayLine.getCompanyCode());
                storageBinPutAway.setPlantId(putAwayLine.getPlantId());
                storageBinPutAway.setLanguageId(putAwayLine.getLanguageId());
                storageBinPutAway.setWarehouseId(putAwayLine.getWarehouseId());
                storageBinPutAway.setBin(putAwayLine.getConfirmedStorageBin());

                StorageBinV2 storageBin = null;
                try {
                    storageBin = mastersService.getaStorageBinV2(storageBinPutAway,
                            authTokenForMastersService.getAccess_token());
                    log.info("storageBin: " + storageBin);
                } catch (Exception e) {
                    throw new BadRequestException("Invalid StorageBin");
                }

                if (storageBin != null) {
                    inventory.setReferenceField10(storageBin.getStorageSectionId());
                    inventory.setReferenceField5(storageBin.getAisleNumber());
                    inventory.setReferenceField6(storageBin.getShelfId());
                    inventory.setReferenceField7(storageBin.getRowId());
                    inventory.setLevelId(String.valueOf(storageBin.getFloorId()));
                    inventory.setBinClassId(storageBin.getBinClassId());
                }

                inventory.setCompanyDescription(putAwayLine.getCompanyDescription());
                inventory.setPlantDescription(putAwayLine.getPlantDescription());
                inventory.setWarehouseDescription(putAwayLine.getWarehouseDescription());

                inventory.setPalletCode("99999");
                inventory.setCaseCode("99999");

                // STCK_TYP_ID
                inventory.setStockTypeId(1L);
                String stockTypeDesc = getStockTypeDesc(putAwayLine.getCompanyCode(), putAwayLine.getPlantId(),
                        putAwayLine.getLanguageId(), putAwayLine.getWarehouseId(), 1L);
                inventory.setStockTypeDescription(stockTypeDesc);
                log.info("StockTypeDescription: " + stockTypeDesc);

                // SP_ST_IND_ID
                inventory.setSpecialStockIndicatorId(1L);

                InventoryV2 existingInventory = inventoryService.getInventoryForInhouseTransferV2(
                        putAwayLine.getCompanyCode(), putAwayLine.getPlantId(), putAwayLine.getLanguageId(),
                        putAwayLine.getWarehouseId(), "99999", putAwayLine.getItemCode(), putAwayLine.getManufacturerName(),
                        putAwayLine.getConfirmedStorageBin());

                Double ALLOC_QTY = 0D;
                if (existingInventory != null) {
                    if (existingInventory.getAllocatedQuantity() != null) {
                        ALLOC_QTY = existingInventory.getAllocatedQuantity();
                        inventory.setAllocatedQuantity(ALLOC_QTY);
                    }
                    if (existingInventory.getAllocatedQuantity() == null) {
                        inventory.setAllocatedQuantity(ALLOC_QTY);
                    }
                    log.info("Inventory Allocated Qty: " + ALLOC_QTY);
                }
                // INV_QTY
                if (existingInventory != null) {
                    inventory.setInventoryQuantity(
                            existingInventory.getInventoryQuantity() + putAwayLine.getPutawayConfirmedQty());
                    log.info("Inventory Qty = inv_qty + pa_cnf_qty: " + existingInventory.getInventoryQuantity() + ", "
                            + putAwayLine.getPutawayConfirmedQty());
                    Double totalQty = inventory.getInventoryQuantity() + inventory.getAllocatedQuantity();
                    inventory.setReferenceField4(totalQty);
                    log.info("Inventory Total Qty: " + totalQty);
                }
                if (existingInventory == null) {
                    inventory.setInventoryQuantity(putAwayLine.getPutawayConfirmedQty());
                    log.info("Inventory Qty = pa_cnf_qty: " + putAwayLine.getPutawayConfirmedQty());
                    Double totalQty = putAwayLine.getPutawayConfirmedQty() + ALLOC_QTY;
                    inventory.setReferenceField4(totalQty);
                    log.info("Inventory Total Qty: " + totalQty);
                }

                /*
                 * Hardcoding Packbarcode as 99999
                 */
                inventory.setPackBarcodes("99999");

                // INV_UOM
                if (putAwayLine.getPutAwayUom() != null) {
                    inventory.setInventoryUom(putAwayLine.getPutAwayUom());
                    log.info("PA UOM: " + putAwayLine.getPutAwayUom());
                }
                inventory.setCreatedBy(putAwayLine.getCreatedBy());

                inventory.setReferenceDocumentNo(putAwayLine.getRefDocNumber());
                inventory.setReferenceOrderNo(putAwayLine.getRefDocNumber());
                inventory.setDeletionIndicator(0L);

                if (existingInventory != null) {
                    inventory.setCreatedOn(existingInventory.getCreatedOn());
                }

                if (existingInventory == null) {
                    inventory.setCreatedOn(new Date());
                }
                inventory.setUpdatedOn(new Date());
                InventoryV2 createdinventory = null;
                inventory.setInventoryId(Long.valueOf(System.currentTimeMillis() + "" + 1));
                    createdinventory = inventoryV2Repository.save(inventory);
                    log.error("----createdinventory--------- :" + createdinventory);

                log.info("created inventory : executed" + createdinventory + " -----> ");
            } catch (Exception e) {
                log.error("Error While Creating Inventory ---> " + e.toString());
                e.printStackTrace();
                throw e;
            }
        }
    }

    /**
     *
     * @param preInboundLineList
     * @param preInboundHeader
     * @return
     */
    public List<InboundLineV2> createInboundLineProcessDirectReceipt(List<PreInboundLineEntityV2> preInboundLineList, PreInboundHeaderEntityV2 preInboundHeader) {
        List<InboundLineV2> toBeCreatedInboundLineList = new ArrayList<>();
        for (PreInboundLineEntityV2 createdPreInboundLine : preInboundLineList) {
            InboundLineV2 inboundLine = new InboundLineV2();
            BeanUtils.copyProperties(createdPreInboundLine, inboundLine, CommonUtils.getNullPropertyNames(createdPreInboundLine));

            inboundLine.setOrderQty(createdPreInboundLine.getOrderQty());
            inboundLine.setAcceptedQty(createdPreInboundLine.getOrderQty());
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

            statusDescription = stagingLineV2Repository.getStatusDescription(24L, preInboundHeader.getLanguageId());
            inboundLine.setStatusId(24L);
            inboundLine.setStatusDescription(statusDescription);
            inboundLine.setDeletionIndicator(0L);
            inboundLine.setCreatedBy(preInboundHeader.getCreatedBy());
            inboundLine.setCreatedOn(preInboundHeader.getCreatedOn());
            toBeCreatedInboundLineList.add(inboundLine);
        }
        return toBeCreatedInboundLineList;
    }
}
