package com.mnrclara.spark.core.service;

import com.mnrclara.spark.core.model.Almailem.*;
import com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3;
import com.mnrclara.spark.core.util.ConditionUtils;
import com.mnrclara.spark.core.util.DatabaseConnectionUtil;
import com.mnrclara.spark.core.util.SparkSessionUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.spark.sql.*;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AmgharaService {

    // SparkSession
    SparkSession spark = SparkSessionUtil.createSparkSession();

    Properties connPropAMG = DatabaseConnectionUtil.getDatabaseConnectionProperties();
    String jdbcUrlAMG = DatabaseConnectionUtil.getJdbcUrlAmghara();

    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    /**
     *
     * @param findBusinessPartner
     * @return
     * @throws Exception
     */
    public List<BusinessPartnerV2> findBusinessPartner(FindBusinessPartner findBusinessPartner) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PARTNER_TYP as businessPartnerType, " +
                            " PARTNER_CODE as partnerCode, " +
                            " PARTNER_NM as partnerName, " +
                            " STATUS_ID as statusId, " +
                            " CTD_BY as createdBy, " +
                            " CTD_ON as createdOn " +
                            " FROM tblbusinesspartner";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "C_ID", findBusinessPartner.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findBusinessPartner.getPlantId());
            ConditionUtils.addCondition(conditions, "LANG_ID", findBusinessPartner.getLanguageId());
            ConditionUtils.addCondition(conditions, "WH_ID", findBusinessPartner.getWarehouseId());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findBusinessPartner.getPartnerCode());
            ConditionUtils.addCondition(conditions, "PARTNER_NM", findBusinessPartner.getPartnerName());
            ConditionUtils.addCondition(conditions, "CTD_BY", findBusinessPartner.getCreatedBy());
            ConditionUtils.numericConditions(conditions, "PARTNER_TYP", findBusinessPartner.getBusinessPartnerType());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findBusinessPartner.getStatusId());
            ConditionUtils.addDateCondition(conditions, "CTD_ON", findBusinessPartner.getStartCreatedOn(), findBusinessPartner.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "UTD_ON", findBusinessPartner.getStartUpdatedOn(), findBusinessPartner.getEndUpdatedOn());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Business Partner SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc( jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<BusinessPartnerV2>
             */
            Encoder<BusinessPartnerV2> businessPartnerEncoder = Encoders.bean(BusinessPartnerV2.class);
            Dataset<BusinessPartnerV2> dataset = data.as(businessPartnerEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<BusinessPartnerV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Business Partner Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);

            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Business Partner Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPreInboundHeaderV2
     * @return
     * @throws Exception
     */
    public List<PreInboundHeaderV2> findPreInboundHeaderv2(FindPreInboundHeaderV2 findPreInboundHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            "LANG_ID as languageId, " +
                            "C_ID as companyCode, " +
                            "PLANT_ID as plantId, " +
                            "WH_ID as warehouseId, " +
                            "PRE_IB_NO as preInboundNo, " +
                            "REF_DOC_NO as refDocNumber, " +
                            "IB_ORD_TYP_ID as inboundOrderTypeId, " +
                            "REF_DOC_TYP as referenceDocumentType, " +
                            "STATUS_ID as statusId, " +
                            "CONT_NO as containerNo, " +
                            "NO_CONTAINERS as noOfContainers, " +
                            "CONT_TYP as containerType, " +
                            "REF_DOC_DATE as refDocDate, " +
                            "REF_FIELD_1 as referenceField1, " +
                            "REF_FIELD_2 as referenceField2, " +
                            "REF_FIELD_3 as referenceField3, " +
                            "REF_FIELD_4 as referenceField4, " +
                            "REF_FIELD_5 as referenceField5, " +
                            "REF_FIELD_6 as referenceField6, " +
                            "REF_FIELD_7 as referenceField7, " +
                            "REF_FIELD_8 as referenceField8, " +
                            "REF_FIELD_9 as referenceField9, " +
                            "REF_FIELD_10 as referenceField10, " +
                            "IS_DELETED as deletionIndicator, " +
                            "CTD_BY as createdBy, " +
                            "CTD_ON as createdOn, " +
                            "UTD_BY as updatedBy, " +
                            "UTD_ON as updatedOn, " +
                            "C_TEXT as companyDescription, " +
                            "PLANT_TEXT as plantDescription, " +
                            "WH_TEXT as warehouseDescription, " +
                            "STATUS_TEXT as statusDescription, " +
                            "MIDDLEWARE_ID as middlewareId, " +
                            "MIDDLEWARE_TABLE as middlewareTable, " +
                            "CSTR_COD as customerCode, " +
                            "TFR_REQ_TYP as transferRequestType, " +
                            "AMS_SUP_INV as amsSupplierInvoiceNo, " +
                            "MANUFACTURER_FULL_NAME as manufacturerFullName " +
                            "FROM tblpreinboundheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "LANG_ID", findPreInboundHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findPreInboundHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findPreInboundHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions, "WH_ID", findPreInboundHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "PRE_IB_NO", findPreInboundHeaderV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPreInboundHeaderV2.getRefDocNumber());
            ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", findPreInboundHeaderV2.getInboundOrderTypeId());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findPreInboundHeaderV2.getStatusId());
            ConditionUtils.addDateCondition(conditions, "CTD_ON", findPreInboundHeaderV2.getStartCreatedOn(), findPreInboundHeaderV2.getEndCreatedOn());

            /*
             * Build WHERE clause
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            log.info("PreInboundHeader SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<PreInboundHeaderV2>
             */
            Encoder<PreInboundHeaderV2> preInboundHeaderEncoder = Encoders.bean(PreInboundHeaderV2.class);
            Dataset<PreInboundHeaderV2> dataset = data.as(preInboundHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PreInboundHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("PreInboundHeader Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find PreInboundHeader Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findContainerReceiptV2
     * @return
     * @throws Exception
     */
    public List<ContainerReceiptV2> findContainerReceiptV2(FindContainerReceiptV2 findContainerReceiptV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_IB_NO as preInboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " CONT_REC_NO as containerReceiptNo, " +
                            " CONT_REC_DATE as containerReceivedDate, " +
                            " CONT_NO as containerNo, " +
                            " STATUS_ID as statusId, " +
                            " CONT_TYP as containerType, " +
                            " PARTNER_CODE as partnerCode, " +
                            " INV_NO as invoiceNo, " +
                            " CONS_TYPE as consignmentType, " +
                            " ORIGIN as origin, " +
                            " PAL_QTY as numberOfPallets, " +
                            " CASE_NO as numberOfCases, " +
                            " DOCK_ALL_NO as dockAllocationNo, " +
                            " REMARK as remarks, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " CTD_BY as createdBy, " +
                            " CTD_ON as createdOn, " +
                            " UTD_BY as updatedBy, " +
                            " UTD_ON as updatedOn, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " PURCHASE_ORDER_NUMBER as purchaseOrderNumber, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable " +
                            " FROM tblcontainerreceipt";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "LANG_ID", findContainerReceiptV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findContainerReceiptV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findContainerReceiptV2.getPlantId());
            ConditionUtils.addCondition(conditions, "WH_ID", findContainerReceiptV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "CONT_REC_NO", findContainerReceiptV2.getContainerReceiptNo());
            ConditionUtils.addCondition(conditions, "CONT_NO", findContainerReceiptV2.getContainerNo());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findContainerReceiptV2.getPartnerCode());
            ConditionUtils.addCondition(conditions, "REF_FIELD_1", findContainerReceiptV2.getUnloadedBy());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findContainerReceiptV2.getStatusId());
            ConditionUtils.addDateCondition(conditions, "CONT_REC_DATE", findContainerReceiptV2.getStartContainerReceivedDate(), findContainerReceiptV2.getEndContainerReceivedDate());
            ConditionUtils.addDateCondition(conditions, "CTD_ON", findContainerReceiptV2.getFromCreatedOn(), findContainerReceiptV2.getToCreatedOn());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Container Receipt SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<ContainerReceiptV2>
             */
            Encoder<ContainerReceiptV2> containerReceiptEncoder = Encoders.bean(ContainerReceiptV2.class);
            Dataset<ContainerReceiptV2> dataset = data.as(containerReceiptEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<ContainerReceiptV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Container Receipt Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Container Receipt Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchGrHeaderV2
     * @return
     * @throws Exception
     */
    public List<GrHeaderV2> findGrHeaderV2(SearchGrHeaderV2 searchGrHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCode, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_IB_NO as preInboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " STG_NO as stagingNo, " +
                            " GR_NO as goodsReceiptNo, " +
                            " PAL_CODE as palletCode, " +
                            " CASE_CODE as caseCode, " +
                            " IB_ORD_TYP_ID as inboundOrderTypeId, " +
                            " STATUS_ID as statusId, " +
                            " GR_MTD as grMethod, " +
                            " CONT_REC_NO as containerReceiptNo, " +
                            " DOCK_ALL_NO as dockAllocationNo, " +
                            " CONT_NO as containerNo, " +
                            " VEH_NO as vehicleNo, " +
                            " EA_DATE as expectedArrivalDate, " +
                            " GR_DATE as goodsReceiptDate, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " GR_CTD_BY as createdBy, " +
                            " GR_CTD_ON as createdOn, " +
                            " GR_UTD_BY as updatedBy, " +
                            " GR_UTD_ON as updatedOn, " +
                            " GR_CNF_BY as confirmedBy, " +
                            " GR_CNF_ON as confirmedOn, " +
                            " ACCEPT_QTY as acceptedQuantity, " +
                            " DAMAGE_QTY as damagedQuantity, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as TransferRequestType, " +
                            " AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                            " REF_DOC_TYPE as referenceDocumentType " +
                            " FROM tblgrheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", searchGrHeaderV2.getInboundOrderTypeId());
            ConditionUtils.addCondition(conditions, "GR_NO", searchGrHeaderV2.getGoodsReceiptNo());
            ConditionUtils.addCondition(conditions, "PRE_IB_NO", searchGrHeaderV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", searchGrHeaderV2.getRefDocNumber());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", searchGrHeaderV2.getStatusId());
            ConditionUtils.addCondition(conditions, "WH_ID", searchGrHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "LANG_ID", searchGrHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", searchGrHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", searchGrHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions, "CASE_CODE", searchGrHeaderV2.getCaseCode());
            ConditionUtils.addCondition(conditions, "GR_CTD_BY", searchGrHeaderV2.getCreatedBy());
            ConditionUtils.addDateCondition(conditions, "GR_CTD_ON", searchGrHeaderV2.getStartCreatedOn(), searchGrHeaderV2.getEndCreatedOn());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("GR Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<GrHeaderV2>
             */
            Encoder<GrHeaderV2> grHeaderEncoder = Encoders.bean(GrHeaderV2.class);
            Dataset<GrHeaderV2> dataset = data.as(grHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<GrHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("GR Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find GR Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchPutAwayHeaderV2
     * @return
     * @throws Exception
     */
    public List<PutAwayHeaderV2> findPutAwayHeaderV2(SearchPutAwayHeaderV2 searchPutAwayHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_IB_NO as preInboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " GR_NO as goodsReceiptNo, " +
                            " IB_ORD_TYP_ID as inboundOrderTypeId, " +
                            " PAL_CODE as palletCode, " +
                            " CASE_CODE as caseCode, " +
                            " PACK_BARCODE as packBarcodes, " +
                            " PA_NO as putAwayNumber, " +
                            " PROP_ST_BIN as proposedStorageBin, " +
                            " PA_QTY as putAwayQuantity, " +
                            " PA_UOM as putAwayUom, " +
                            " STR_TYP_ID as strategyTypeId, " +
                            " ST_NO as strategyNo, " +
                            " PROP_HE_NO as proposedHandlingEquipment, " +
                            " ASS_USER_ID as assignedUserId, " +
                            " STATUS_ID as statusId, " +
                            " QTY_TYPE as quantityType, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " IS_DELETED as deletionIndicator, " +
                            " PA_CTD_BY as createdBy, " +
                            " PA_CTD_ON as createdOn, " +
                            " PA_UTD_BY as updatedBy, " +
                            " PA_UTD_ON as updatedOn, " +
                            " PA_CNF_BY as confirmedBy, " +
                            " PA_CNF_ON as confirmedOn, " +
                            " INV_QTY as inventoryQuantity, " +
                            " BARCODE_ID as barcodeId, " +
                            " MFR_DATE as manufacturerDate, " +
                            " EXP_DATE as expiryDate, " +
                            " MFR_CODE as manufacturerCode, " +
                            " MFR_NAME as manufacturerName, " +
                            " ORIGIN as origin, " +
                            " BRAND as brand, " +
                            " ORD_QTY as orderQty, " +
                            " CBM as cbm, " +
                            " CBM_UNIT as cbmUnit, " +
                            " CBM_QTY as cbmQuantity, " +
                            " APP_STATUS as approvalStatus, " +
                            " REMARK as remark, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " ACTUAL_PACK_BARCODE as actualPackBarcodes, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                            " REF_DOC_TYPE as referenceDocumentType, " +
                            " TRANSFER_ORDER_DATE as transferOrderDate, " +
                            " IS_COMPLETED as isCompleted, " +
                            " IS_CANCELLED as isCancelled, " +
                            " M_UPDATED_ON as mUpdatedOn, " +
                            " SOURCE_BRANCH_CODE as sourceBranchCode, " +
                            " SOURCE_COMPANY_CODE as sourceCompanyCode, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as TransferRequestType, " +
                            " AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                            " LEVEL_ID as levelId " +
                            " FROM tblputawayheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", searchPutAwayHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", searchPutAwayHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PACK_BARCODE", searchPutAwayHeaderV2.getPackBarcodes());
            ConditionUtils.addCondition(conditions, "PA_NO", searchPutAwayHeaderV2.getPutAwayNumber());
            ConditionUtils.addCondition(conditions, "PROP_ST_BIN", searchPutAwayHeaderV2.getProposedStorageBin());
            ConditionUtils.addCondition(conditions, "MFR_CODE", searchPutAwayHeaderV2.getManufacturerCode());
            ConditionUtils.addCondition(conditions, "MFR_NAME", searchPutAwayHeaderV2.getManufacturerName());
            ConditionUtils.addCondition(conditions, "ORIGIN", searchPutAwayHeaderV2.getOrigin());
            ConditionUtils.addCondition(conditions, "BRAND", searchPutAwayHeaderV2.getBrand());
            ConditionUtils.addCondition(conditions, "PROP_HE_NO", searchPutAwayHeaderV2.getProposedHandlingEquipment());
            ConditionUtils.addCondition(conditions, "BARCODE_ID", searchPutAwayHeaderV2.getBarcodeId());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", searchPutAwayHeaderV2.getStatusId());
            ConditionUtils.addCondition(conditions, "PA_CTD_BY", searchPutAwayHeaderV2.getCreatedBy());
            ConditionUtils.addDateCondition(conditions, "PA_CTD_ON", searchPutAwayHeaderV2.getStartCreatedOn(), searchPutAwayHeaderV2.getEndCreatedOn());

            /*
             * v2 fields
             */
            ConditionUtils.addCondition(conditions, "C_ID", searchPutAwayHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", searchPutAwayHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions, "LANG_ID", searchPutAwayHeaderV2.getLanguageId());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Put Away Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<PutAwayHeaderV2>
             */
            Encoder<PutAwayHeaderV2> putAwayHeaderEncoder = Encoders.bean(PutAwayHeaderV2.class);
            Dataset<PutAwayHeaderV2> dataset = data.as(putAwayHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PutAwayHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Put Away Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Put Away Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findStagingHeaderV2
     * @return
     * @throws Exception
     */
    public List<StagingHeaderV2> findStagingHeader(FindStagingHeaderV2 findStagingHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCode, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_IB_NO as preInboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " STG_NO as stagingNo, " +
                            " IB_ORD_TYP_ID as inboundOrderTypeId, " +
                            " STATUS_ID as statusId, " +
                            " CONT_REC_NO as containerReceiptNo, " +
                            " DOCK_ALL_NO as dockAllocationNo, " +
                            " CONT_NO as containerNo, " +
                            " VEH_NO as vechicleNo, " +
                            " GR_MTD as grMtd, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " ST_CTD_BY as createdBy, " +
                            " ST_CTD_ON as createdOn, " +
                            " ST_UTD_BY as updatedBy, " +
                            " ST_UTD_ON as updatedOn, " +
                            " ST_CNF_BY as confirmedBy, " +
                            " ST_CNF_ON as confirmedOn, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as TransferRequestType, " +
                            " AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                            " REF_DOC_TYPE as referenceDocumentType " +
                            " FROM tblstagingheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", findStagingHeaderV2.getInboundOrderTypeId());
            ConditionUtils.addCondition(conditions, "STG_NO", findStagingHeaderV2.getStagingNo());
            ConditionUtils.addCondition(conditions, "PRE_IB_NO", findStagingHeaderV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findStagingHeaderV2.getRefDocNumber());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findStagingHeaderV2.getStatusId());
            ConditionUtils.addCondition(conditions, "WH_ID", findStagingHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "ST_CTD_BY", findStagingHeaderV2.getCreatedBy());
            ConditionUtils.addCondition(conditions, "C_ID", findStagingHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findStagingHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions, "LANG_ID", findStagingHeaderV2.getLanguageId());
            ConditionUtils.addDateCondition(conditions, "ST_CTD_ON", findStagingHeaderV2.getStartCreatedOn(), findStagingHeaderV2.getEndCreatedOn());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Staging Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<StagingHeaderV2>
             */
            Encoder<StagingHeaderV2> stagingHeaderEncoder = Encoders.bean(StagingHeaderV2.class);
            Dataset<StagingHeaderV2> dataset = data.as(stagingHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<StagingHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Staging Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Staging Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findInboundHeader
     * @return
     * @throws Exception
     */
    public List<InboundHeaderV2> findInboundHeader(FindInboundHeaderV2 findInboundHeader) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCode, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " PRE_IB_NO as preInboundNo, " +
                            " STATUS_ID as statusId, " +
                            " IB_ORD_TYP_ID as inboundOrderTypeId, " +
                            " CONT_NO as containerNo, " +
                            " VEH_NO as vechicleNo, " +
                            " IB_TEXT as headerText, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " CTD_BY as createdBy, " +
                            " CTD_ON as createdOn, " +
                            " UTD_BY as updatedBy, " +
                            " UTD_ON as updatedOn, " +
                            " IB_CNF_BY as confirmedBy, " +
                            " IB_CNF_ON as confirmedOn, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " PURCHASE_ORDER_NUMBER as purchaseOrderNumber, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                            " REF_DOC_TYPE as referenceDocumentType, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as TransferRequestType, " +
                            " AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                            " COUNT_OF_ORD_LINES as countOfOrderLines, " +
                            " RECEIVED_LINES as receivedLines " +
                            " FROM tblinboundheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", findInboundHeader.getWarehouseId());
            ConditionUtils.addCondition(conditions, "CONT_NO", findInboundHeader.getContainerNo());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findInboundHeader.getStatusId());
            ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", findInboundHeader.getInboundOrderTypeId());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findInboundHeader.getRefDocNumber());

            /*
             * v2 fields
             */
            ConditionUtils.addCondition(conditions, "C_ID", findInboundHeader.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findInboundHeader.getPlantId());
            ConditionUtils.addCondition(conditions, "LANG_ID", findInboundHeader.getLanguageId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON", findInboundHeader.getStartCreatedOn(), findInboundHeader.getEndCreatedOn());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Inbound Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<InboundHeaderV2>
             */
            Encoder<InboundHeaderV2> inboundHeaderEncoder = Encoders.bean(InboundHeaderV2.class);
            Dataset<InboundHeaderV2> dataset = data.as(inboundHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InboundHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Inbound Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Inbound Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPreObHeader
     * @return
     * @throws Exception
     */
    public List<PreOutboundHeaderV2> findPreOutboundHeader(FindPreOutboundHeaderV2 findPreObHeader) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " PRE_OB_NO as preOutboundNo, " +
                            " PARTNER_CODE as partnerCode, " +
                            " OB_ORD_TYP_ID as outboundOrderTypeId, " +
                            " REF_DOC_TYP as referenceDocumentType, " +
                            " STATUS_ID as statusId, " +
                            " REF_DOC_DATE as refDocDate, " +
                            " REQ_DEL_DATE as requiredDeliveryDate, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REMARK as remarks, " +
                            " PRE_OB_CTD_BY as createdBy, " +
                            " PRE_OB_CTD_ON as createdOn, " +
                            " PRE_OB_UTD_BY as updatedBy, " +
                            " PRE_OB_UTD_ON as updatedOn, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " SALES_ORDER_NUMBER as salesOrderNumber, " +
                            " PICK_LIST_NUMBER as pickListNumber, " +
                            " TOKEN_NUMBER as tokenNumber, " +
                            " FROM_BRANCH_CODE as fromBranchCode, " +
                            " IS_COMPLETED as isCompleted, " +
                            " IS_CANCELLED as isCancelled, " +
                            " M_UPDATED_ON as mUpdatedOn, " +
                            " TARGET_BRANCH_CODE as targetBranchCode, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as TransferRequestType, " +
                            " IMS_SALE_TYP_CODE as imsSaleTypeCode " +
                            " FROM tblpreoutboundheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", findPreObHeader.getWarehouseId());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPreObHeader.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PRE_OB_NO", findPreObHeader.getPreOutboundNo());
            ConditionUtils.numericConditions(conditions, "OB_ORD_TYP_ID", findPreObHeader.getOutboundOrderTypeId());
            ConditionUtils.addCondition(conditions, "REF_FIELD_1", findPreObHeader.getSoType());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPreObHeader.getSoNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findPreObHeader.getPartnerCode());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findPreObHeader.getStatusId());
            ConditionUtils.addCondition(conditions, "PRE_OB_CTD_BY", findPreObHeader.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "REQ_DEL_DATE", findPreObHeader.getStartRequiredDeliveryDate(), findPreObHeader.getEndRequiredDeliveryDate());
            ConditionUtils.addDateCondition(conditions, "REF_DOC_DATE", findPreObHeader.getStartOrderDate(), findPreObHeader.getEndOrderDate());
            ConditionUtils.addDateCondition(conditions, "PRE_OB_CTD_ON", findPreObHeader.getStartCreatedOn(), findPreObHeader.getEndCreatedOn());

            /*
             * v2 fields
             */
            ConditionUtils.addCondition(conditions, "C_ID", findPreObHeader.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "LANG_ID", findPreObHeader.getLanguageId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findPreObHeader.getPlantId());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Pre Outbound Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<PreOutboundHeaderV2>
             */
            Encoder<PreOutboundHeaderV2> preOutboundHeaderEncoder = Encoders.bean(PreOutboundHeaderV2.class);
            Dataset<PreOutboundHeaderV2> dataset = data.as(preOutboundHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PreOutboundHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Pre Outbound Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Pre Outbound Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findOrderManagementLine
     * @return
     * @throws Exception
     */
    public List<OrderManagementLineV2> findOrderManagementLine(FindOrderManagementLineV2 findOrderManagementLine) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_OB_NO as preOutboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " PARTNER_CODE as partnerCode, " +
                            " OB_LINE_NO as lineNumber, " +
                            " ITM_CODE as itemCode, " +
                            " PROP_ST_BIN as proposedStorageBin, " +
                            " PROP_PACK_BARCODE as proposedPackBarCode, " +
                            " PU_NO as pickupNumber, " +
                            " VAR_ID as variantCode, " +
                            " VAR_SUB_ID as variantSubCode, " +
                            " OB_ORD_TYP_ID as outboundOrderTypeId, " +
                            " STATUS_ID as statusId, " +
                            " STCK_TYP_ID as stockTypeId, " +
                            " SP_ST_IND_ID as specialStockIndicatorId, " +
                            " ITEM_TEXT as description, " +
                            " MFR_PART as manufacturerPartNo, " +
                            " HSN_CODE as hsnCode, " +
                            " ITM_BARCODE as itemBarcode, " +
                            " ORD_QTY as orderQty, " +
                            " ORD_UOM as orderUom, " +
                            " INV_QTY as inventoryQty, " +
                            " ALLOC_QTY as allocatedQty, " +
                            " RE_ALLOC_QTY as reAllocatedQty, " +
                            " STR_TYP_ID as strategyTypeId, " +
                            " ST_NO as strategyNo, " +
                            " REQ_DEL_DATE as requiredDeliveryDate, " +
                            " PROP_STR_NO as proposedBatchSerialNumber, " +
                            " PROP_PAL_CODE as proposedPalletCode, " +
                            " PROP_CASE_CODE as proposedCaseCode, " +
                            " PROP_HE_NO as proposedHeNo, " +
                            " PROP_PICKER_ID as proposedPicker, " +
                            " ASS_PICKER_ID as assignedPickerId, " +
                            " REASS_PICKER_ID as reassignedPickerId, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " RE_ALLOC_BY as reAllocatedBy, " +
                            " RE_ALLOC_ON as reAllocatedOn, " +
                            " PICK_UP_CTD_BY as pickupCreatedBy, " +
                            " PICK_UP_CTD_ON as pickupCreatedOn, " +
                            " PICK_UP_UTD_BY as pickupUpdatedBy, " +
                            " PICK_UP_UTD_ON as pickupUpdatedOn, " +
                            " PICKER_ASSIGN_BY as pickerAssignedBy, " +
                            " PICKER_ASSIGN_ON as pickerAssignedOn, " +
                            " PICKER_REASSIGN_BY as pickerReassignedBy, " +
                            " PICKER_REASSIGN_ON as pickerReassignedOn, " +

                            //v2 fields
                            " MFR_CODE as manufacturerCode, " +
                            " MFR_NAME as manufacturerName, " +
                            " ORIGIN as origin, " +
                            " BRAND as brand, " +
                            " PARTNER_ITEM_BARCODE as partnerItemBarcode, " +
                            " LEVEL_ID as levelId, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_HEADER_ID as middlewareHeaderId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " REF_DOC_TYPE as referenceDocumentType, " +
                            " SUPPLIER_INVOICE_NO as supplierInvoiceNo, " +
                            " SALES_ORDER_NUMBER as salesOrderNumber, " +
                            " PICK_LIST_NUMBER as pickListNumber, " +
                            " TOKEN_NUMBER as tokenNumber, " +
                            " MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                            " TRANSFER_ORDER_NO as transferOrderNo, " +
                            " RET_ORDER_NO as returnOrderNo, " +
                            " TARGET_BRANCH_CODE as targetBranchCode, " +
                            " IS_COMPLETED as isCompleted, " +
                            " IS_CANCELLED as isCancelled, " +
                            " IMS_SALE_TYP_CODE as imsSaleTypeCode " +
                            " FROM tblordermangementline";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", findOrderManagementLine.getWarehouseId());
            ConditionUtils.addCondition(conditions, "PRE_OB_NO", findOrderManagementLine.getPreOutboundNo());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findOrderManagementLine.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findOrderManagementLine.getPartnerCode());
            ConditionUtils.addCondition(conditions, "ITM_CODE", findOrderManagementLine.getItemCode());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findOrderManagementLine.getStatusId());
            ConditionUtils.numericConditions(conditions, "OB_ORD_TYP_ID", findOrderManagementLine.getOutboundOrderTypeId());
            ConditionUtils.addCondition(conditions, "ITEM_TEXT", findOrderManagementLine.getDescription());
            ConditionUtils.addCondition(conditions, "REF_FIELD_1", findOrderManagementLine.getSoType());

            ConditionUtils.addDateCondition(conditions, "REQ_DEL_DATE",
                    findOrderManagementLine.getStartRequiredDeliveryDate(),
                    findOrderManagementLine.getEndRequiredDeliveryDate());

            //v2 fields
            ConditionUtils.addCondition(conditions, "LANG_ID", findOrderManagementLine.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findOrderManagementLine.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findOrderManagementLine.getPlantId());
            ConditionUtils.addCondition(conditions, "MFR_NAME", findOrderManagementLine.getManufacturerName());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Order Management Line SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<OrderManagementLineV2>
             */
            Encoder<OrderManagementLineV2> orderManagementLineEncoder = Encoders.bean(OrderManagementLineV2.class);
            Dataset<OrderManagementLineV2> dataset = data.as(orderManagementLineEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<OrderManagementLineV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Order Management Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Order Management Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPickupHeaderV2
     * @return
     * @throws Exception
     */
    public List<PickupHeaderV2> findPickupHeaderV2(FindPickupHeaderV2 findPickupHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_OB_NO as preOutboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " PARTNER_CODE as partnerCode, " +
                            " PU_NO as pickupNumber, " +
                            " OB_LINE_NO as lineNumber, " +
                            " ITM_CODE as itemCode, " +
                            " PROP_ST_BIN as proposedStorageBin, " +
                            " PROP_PACK_BARCODE as proposedPackBarCode, " +
                            " OB_ORD_TYP_ID as outboundOrderTypeId, " +
                            " PICK_TO_QTY as pickToQty, " +
                            " PICK_UOM as pickUom, " +
                            " STCK_TYP_ID as stockTypeId, " +
                            " SP_ST_IND_ID as specialStockIndicatorId, " +
                            " MFR_PART as manufacturerPartNo, " +
                            " STATUS_ID as statusId, " +
                            " ASS_PICKER_ID as assignedPickerId, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REMARK as remarks, " +
                            " PICK_CTD_BY as pickupCreatedBy, " +
                            " PICK_CTD_ON as pickupCreatedOn, " +
                            " PICK_CNF_BY as pickConfimedBy, " +
                            " PICK_CNF_ON as pickConfimedOn, " +
                            " PICK_UTD_BY as pickUpdatedBy, " +
                            " PICK_UTD_ON as pickUpdatedOn, " +
                            " PICK_REV_BY as pickupReversedBy, " +
                            " PICK_REV_ON as pickupReversedOn, " +

                            // V2 fields
                            " INV_QTY as inventoryQuantity, " +
                            " MFR_CODE as manufacturerCode, " +
                            " MFR_NAME as manufacturerName, " +
                            " ORIGIN as origin, " +
                            " BRAND as brand, " +
                            " PARTNER_ITEM_BARCODE as partnerItemBarcode, " +
                            " LEVEL_ID as levelId, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " REF_DOC_TYPE as referenceDocumentType, " +
                            " SALES_ORDER_NUMBER as salesOrderNumber, " +
                            " SALES_INVOICE_NUMBER as salesInvoiceNumber, " +
                            " SUPPLIER_INVOICE_NO as supplierInvoiceNo, " +
                            " PICK_LIST_NUMBER as pickListNumber, " +
                            " TOKEN_NUMBER as tokenNumber, " +
                            " FROM_BRANCH_CODE as fromBranchCode, " +
                            " IS_COMPLETED as isCompleted, " +
                            " IS_CANCELLED as isCancelled, " +
                            " M_UPDATED_ON as mUpdatedOn, " +
                            " TARGET_BRANCH_CODE as targetBranchCode, " +
                            " CUSTOMER_NAME as customerName, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as transferRequestType, " +
                            " IMS_SALE_TYP_CODE as imsSaleTypeCode " +
                            " FROM tblpickupheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", findPickupHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPickupHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findPickupHeaderV2.getPartnerCode());
            ConditionUtils.addCondition(conditions, "PU_NO", findPickupHeaderV2.getPickupNumber());
            ConditionUtils.addCondition(conditions, "ITM_CODE", findPickupHeaderV2.getItemCode());
            ConditionUtils.addCondition(conditions, "PROP_ST_BIN", findPickupHeaderV2.getProposedStorageBin());
            ConditionUtils.addCondition(conditions, "PROP_PACK_BARCODE", findPickupHeaderV2.getProposedPackCode());
            ConditionUtils.numericConditions(conditions, "OB_ORD_TYP_ID", findPickupHeaderV2.getOutboundOrderTypeId());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findPickupHeaderV2.getStatusId());
            ConditionUtils.addCondition(conditions, "REF_FIELD_1", findPickupHeaderV2.getSoType());
            ConditionUtils.addCondition(conditions, "ASS_PICKER_ID", findPickupHeaderV2.getAssignedPickerId());
            ConditionUtils.addCondition(conditions, "LEVEL_ID", findPickupHeaderV2.getLevelId());

            // V2 fields
            ConditionUtils.addCondition(conditions, "LANG_ID", findPickupHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findPickupHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findPickupHeaderV2.getPlantId());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Pickup Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<PickupHeaderV2>
             */
            Encoder<PickupHeaderV2> pickupHeaderEncoder = Encoders.bean(PickupHeaderV2.class);
            Dataset<PickupHeaderV2> dataset = data.as(pickupHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PickupHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Pickup Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Pickup Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findQualityHeaderV2
     * @return
     * @throws Exception
     */
    public List<QualityHeaderV2> findQualityHeaderV2(FindQualityHeaderV2 findQualityHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_OB_NO as preOutboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " PARTNER_CODE as partnerCode, " +
                            " PU_NO as pickupNumber, " +
                            " QC_NO as qualityInspectionNo, " +
                            " PICK_HE_NO as actualHeNo, " +
                            " OB_ORD_TYP_ID as outboundOrderTypeId, " +
                            " STATUS_ID as statusId, " +
                            " QC_TO_QTY as qcToQty, " +
                            " QC_UOM as qcUom, " +
                            " MFR_PART as manufacturerPartNo, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REMARK as remarks, " +
                            " QC_CTD_BY as qualityCreatedBy, " +
                            " QC_CTD_ON as qualityCreatedOn, " +
                            " QC_CNF_BY as qualityConfirmedBy, " +
                            " QC_CNF_ON as qualityConfirmedOn, " +
                            " QC_UTD_BY as qualityUpdatedBy, " +
                            " QC_UTD_ON as qualityUpdatedOn, " +
                            " QC_REV_BY as qualityReversedBy, " +
                            " QC_REV_ON as qualityReversedOn, " +

                            // V2 fields
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " REF_DOC_TYPE as referenceDocumentType, " +
                            " SALES_ORDER_NUMBER as salesOrderNumber, " +
                            " SALES_INVOICE_NUMBER as salesInvoiceNumber, " +
                            " SUPPLIER_INVOICE_NO as supplierInvoiceNo, " +
                            " PICK_LIST_NUMBER as pickListNumber, " +
                            " TOKEN_NUMBER as tokenNumber, " +
                            " MFR_NAME as manufacturerName, " +
                            " TARGET_BRANCH_CODE as targetBranchCode, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as transferRequestType, " +
                            " IMS_SALE_TYP_CODE as imsSaleTypeCode " +
                            " FROM tblqualityheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findQualityHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findQualityHeaderV2.getPartnerCode());
            ConditionUtils.addCondition(conditions, "QC_NO", findQualityHeaderV2.getQualityInspectionNo());
            ConditionUtils.addCondition(conditions, "PICK_HE_NO", findQualityHeaderV2.getActualHeNo());
            ConditionUtils.numericConditions(conditions, "OB_ORD_TYP_ID", findQualityHeaderV2.getOutboundOrderTypeId());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findQualityHeaderV2.getStatusId());
            ConditionUtils.addCondition(conditions, "REF_FIELD_1", findQualityHeaderV2.getSoType());
            ConditionUtils.addCondition(conditions, "WH_ID", findQualityHeaderV2.getWarehouseId());

            ConditionUtils.addDateCondition(conditions, "QC_CTD_ON",
                    findQualityHeaderV2.getStartQualityCreatedOn(),
                    findQualityHeaderV2.getEndQualityCreatedOn());

            // V2 fields
            ConditionUtils.addCondition(conditions, "LANG_ID", findQualityHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findQualityHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findQualityHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions, "PRE_OB_NO", findQualityHeaderV2.getPreOutboundNo());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Quality Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<QualityHeaderV2>
             */
            Encoder<QualityHeaderV2> qualityHeaderEncoder = Encoders.bean(QualityHeaderV2.class);
            Dataset<QualityHeaderV2> dataset = data.as(qualityHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<QualityHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Quality Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Quality Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findOutBoundHeaderV2
     * @return
     * @throws Exception
     */
    public List<OutBoundHeaderV2> findOutBoundHeaderV2(FindOutBoundHeaderV2 findOutBoundHeaderV2) throws Exception {
        try {
            String sqlQuery =
                    "SELECT " +
                            " LANG_ID as languageId, " +
                            " C_ID as companyCodeId, " +
                            " PLANT_ID as plantId, " +
                            " WH_ID as warehouseId, " +
                            " PRE_OB_NO as preOutboundNo, " +
                            " REF_DOC_NO as refDocNumber, " +
                            " PARTNER_CODE as partnerCode, " +
                            " DLV_ORD_NO as deliveryOrderNo, " +
                            " REF_DOC_TYP as referenceDocumentType, " +
                            " OB_ORD_TYP_ID as outboundOrderTypeId, " +
                            " STATUS_ID as statusId, " +
                            " REF_DOC_DATE as refDocDate, " +
                            " REQ_DEL_DATE as requiredDeliveryDate, " +
                            " REF_FIELD_1 as referenceField1, " +
                            " REF_FIELD_2 as referenceField2, " +
                            " REF_FIELD_3 as referenceField3, " +
                            " REF_FIELD_4 as referenceField4, " +
                            " REF_FIELD_5 as referenceField5, " +
                            " REF_FIELD_6 as referenceField6, " +
                            " REF_FIELD_7 as referenceField7, " +
                            " REF_FIELD_8 as referenceField8, " +
                            " REF_FIELD_9 as referenceField9, " +
                            " REF_FIELD_10 as referenceField10, " +
                            " IS_DELETED as deletionIndicator, " +
                            " REMARK as remarks, " +
                            " DLV_CTD_BY as createdBy, " +
                            " DLV_CTD_ON as createdOn, " +
                            " DLV_CNF_BY as deliveryConfirmedBy, " +
                            " DLV_CNF_ON as deliveryConfirmedOn, " +
                            " DLV_UTD_BY as updatedBy, " +
                            " DLV_UTD_ON as updatedOn, " +
                            " DLV_REV_BY as reversedBy, " +
                            " DLV_REV_ON as reversedOn, " +

                            // V2 fields
                            " INVOICE_NO as invoiceNumber, " +
                            " C_TEXT as companyDescription, " +
                            " PLANT_TEXT as plantDescription, " +
                            " WH_TEXT as warehouseDescription, " +
                            " STATUS_TEXT as statusDescription, " +
                            " MIDDLEWARE_ID as middlewareId, " +
                            " MIDDLEWARE_TABLE as middlewareTable, " +
                            " SALES_ORDER_NUMBER as salesOrderNumber, " +
                            " SALES_INVOICE_NUMBER as salesInvoiceNumber, " +
                            " PICK_LIST_NUMBER as pickListNumber, " +
                            " INVOICE_DATE as invoiceDate, " +
                            " DELIVERY_TYPE as deliveryType, " +
                            " CUSTOMER_ID as customerId, " +
                            " CUSTOMER_NAME as customerName, " +
                            " ADDRESS as address, " +
                            " PHONE_NUMBER as phoneNumber, " +
                            " ALTERNATE_NO as alternateNo, " +
                            " STATUS as status, " +
                            " SUPPLIER_INVOICE_NO as supplierInvoiceNo, " +
                            " TOKEN_NUMBER as tokenNumber, " +
                            " FROM_BRANCH_CODE as fromBranchCode, " +
                            " IS_COMPLETED as isCompleted, " +
                            " IS_CANCELLED as isCancelled, " +
                            " M_UPDATED_ON as mUpdatedOn, " +
                            " PICK_LINE_COUNT as countOfPickedLine, " +
                            " SUM_PICK_QTY as sumOfPickedQty, " +
                            " CSTR_COD as customerCode, " +
                            " TFR_REQ_TYP as TransferRequestType, " +
                            " IMS_SALE_TYP_CODE as imsSaleTypeCode " +
                            " FROM tbloutboundheader";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", findOutBoundHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findOutBoundHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findOutBoundHeaderV2.getPartnerCode());
            ConditionUtils.addCondition(conditions, "REF_FIELD_1", findOutBoundHeaderV2.getSoType());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", findOutBoundHeaderV2.getStatusId());
            ConditionUtils.numericConditions(conditions, "OB_ORD_TYP_ID", findOutBoundHeaderV2.getOutboundOrderTypeId());

            ConditionUtils.addDateCondition(conditions, "REQ_DEL_DATE",
                    findOutBoundHeaderV2.getStartRequiredDeliveryDate(),
                    findOutBoundHeaderV2.getEndRequiredDeliveryDate());

            ConditionUtils.addDateCondition(conditions, "DLV_CNF_ON",
                    findOutBoundHeaderV2.getStartDeliveryConfirmedOn(),
                    findOutBoundHeaderV2.getEndDeliveryConfirmedOn());

            // V2 fields
            ConditionUtils.addCondition(conditions, "LANG_ID", findOutBoundHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findOutBoundHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findOutBoundHeaderV2.getPlantId());

            /*
             * Build SQL Query
             */
            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }
            log.info("Out Bound Header SQL Query --> {}", sqlQuery);

            /*
             * Read Data from Amghara DB using Spark JDBC
             */
            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            log.info("JDBC URL --> {}", jdbcUrlAMG);

            /*
             * Convert Dataset<Row> to Dataset<OutBoundHeaderV2>
             */
            Encoder<OutBoundHeaderV2> outBoundHeaderEncoder = Encoders.bean(OutBoundHeaderV2.class);
            Dataset<OutBoundHeaderV2> dataset = data.as(outBoundHeaderEncoder);

            /*
             * Run collect asynchronously with timeout
             */
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<OutBoundHeaderV2>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Out Bound Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Out Bound Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findOutBoundReversal
     * @return
     * @throws Exception
     */
    public List<OutBoundReversalV2> findOutBoundReversal(FindOutBoundReversalV2 findOutBoundReversal) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "OB_REVERSAL_NO as outboundReversalNo, "
                    + "REVERSAL_TYPE as reversalType, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PARTNER_CODE as partnerCode, "
                    + "ITM_CODE as itemCode, "
                    + "PACK_BARCODE as packBarcode, "
                    + "REV_QTY as reversedQty, "
                    + "STATUS_ID as statusId, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "OB_REV_BY as reversedBy, "
                    + "OB_REV_ON as reversedOn, "
                    //v2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "MFR_NAME as manufacturerName, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "PARTNER_ITEM_BARCODE as barcodeId "
                    + "FROM tbloutboundreversal";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "OB_REVERSAL_NO", findOutBoundReversal.getOutboundReversalNo());
            ConditionUtils.addCondition(conditions, "REVERSAL_TYPE", findOutBoundReversal.getReversalType());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findOutBoundReversal.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", findOutBoundReversal.getPartnerCode());
            ConditionUtils.addCondition(conditions, "ITM_CODE", findOutBoundReversal.getItemCode());
            ConditionUtils.addCondition(conditions, "PACK_BARCODE", findOutBoundReversal.getPackBarcode());
            ConditionUtils.addCondition(conditions, "OB_REV_BY", findOutBoundReversal.getReversedBy());

            ConditionUtils.numericConditions(conditions, "STATUS_ID", findOutBoundReversal.getStatusId());

            ConditionUtils.addDateCondition(conditions, "OB_REV_ON",
                    findOutBoundReversal.getStartReversedOn(), findOutBoundReversal.getEndReversedOn());

            //v2 fields
            ConditionUtils.addCondition(conditions, "LANG_ID", findOutBoundReversal.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findOutBoundReversal.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findOutBoundReversal.getPlantId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000")
                    .option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<OutBoundReversalV2> encoder = Encoders.bean(OutBoundReversalV2.class);
            Dataset<OutBoundReversalV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<OutBoundReversalV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find OutBound Reversal Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }
        } catch (Exception e) {
            log.error("Find OutBound Reversal Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchStorageBin
     * @return
     * @throws Exception
     */
    public List<StorageBin> findStorageBin(SearchStorageBin searchStorageBin) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "ST_BIN as storageBin, "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "FL_ID as floorId, "
                    + "LEVEL_ID as levelId, "
                    + "ST_SEC_ID as storageSectionId, "
                    + "ROW_ID as rowId, "
                    + "AISLE_ID as aisleNumber, "
                    + "SPAN_ID as spanId, "
                    + "SHELF_ID as shelfId, "
                    + "BIN_SECTION_ID as binSectionId, "
                    + "ST_TYP_ID as storageTypeId, "
                    + "BIN_CL_ID as binClassId, "
                    + "OCC_VOL as occupiedVolume, "
                    + "OCC_WT as occupiedWeight, "
                    + "OCC_QTY as occupiedQuantity, "
                    + "REMAIN_VOL as remainingVolume, "
                    + "REMAIN_WT as remainingWeight, "
                    + "REMAIN_QTY as remainingQuantity, "
                    + "TOT_VOL as totalVolume, "
                    + "TOT_QTY as totalQuantity, "
                    + "TOT_WT as totalWeight, "
                    + "ST_BIN_TEXT as description, "
                    + "BIN_BAR as binBarcode, "
                    + "PUTAWAY_BLOCK as putawayBlock, "
                    + "PICK_BLOCK as pickingBlock, "
                    + "BLK_REASON as blockReason, "
                    + "STATUS_ID as statusId, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "CTD_BY as createdBy, "
                    + "CTD_ON as createdOn, "
                    + "UTD_ON as updatedOn, "
                    + "UTD_BY as updatedBy, "
                    // v2 fields
                    + "CAP_CHECK as capacityCheck, "
                    + "ALLOC_VOL as allocatedVolume, "
                    + "CAP_UNIT as capacityUnit, "
                    + "CAP_UOM as capacityUom, "
                    + "LENGTH as length, "
                    + "WIDTH as width, "
                    + "HEIGHT as height, "
                    + "CAP_UOM as quantity, "
                    + "WEIGHT as weight "
                    + "FROM tblstoragebin";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "AISLE_ID", searchStorageBin.getAisleNumber());
            ConditionUtils.addCondition(conditions, "ST_BIN", searchStorageBin.getStorageBin());
            ConditionUtils.addCondition(conditions, "WH_ID", searchStorageBin.getWarehouseId());
//            ConditionUtils.addCondition(conditions, "FL_ID", searchStorageBin.getFloorId());

            List<String> floorId = null;
            if (searchStorageBin.getFloorId() != null) {
                floorId = searchStorageBin.getFloorId().stream().map(String::valueOf).collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "FL_ID", floorId);

            ConditionUtils.addCondition(conditions, "ST_SEC_ID", searchStorageBin.getStorageSectionId());
            ConditionUtils.addCondition(conditions, "ROW_ID", searchStorageBin.getRowId());
            ConditionUtils.addCondition(conditions, "LANG_ID", searchStorageBin.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", searchStorageBin.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", searchStorageBin.getPlantId());
            ConditionUtils.addCondition(conditions, "SPAN_ID", searchStorageBin.getSpanId());
            ConditionUtils.addCondition(conditions, "SHELF_ID", searchStorageBin.getShelfId());

            ConditionUtils.numericConditions(conditions, "STATUS_ID", searchStorageBin.getStatusId());

            ConditionUtils.addCondition(conditions, "CTD_BY", searchStorageBin.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "CTD_ON",
                    searchStorageBin.getStartCreatedOn(), searchStorageBin.getEndCreatedOn());

            ConditionUtils.addDateCondition(conditions, "UTD_ON",
                    searchStorageBin.getStartUpdatedOn(), searchStorageBin.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000")
                    .option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<StorageBin> encoder = Encoders.bean(StorageBin.class);
            Dataset<StorageBin> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<StorageBin>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Storage Bin Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }
        } catch (Exception e) {
            log.error("Find Storage Bin Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchPickupLine
     * @return
     * @throws Exception
     */
    public List<PickupLine> findPickupLines(SearchPickupLineV2 searchPickupLine) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PARTNER_CODE as partnerCode, "
                    + "OB_LINE_NO as lineNumber, "
                    + "PU_NO as pickupNumber, "
                    + "ITM_CODE as itemCode, "
                    + "PICK_HE_NO as actualHeNo, "
                    + "PICK_ST_BIN as pickedStorageBin, "
                    + "PICK_PACK_BARCODE as pickedPackCode, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "PICK_CNF_QTY as pickConfirmQty, "
                    + "ALLOC_QTY as allocatedQty, "
                    + "PICK_UOM as pickUom, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "ITEM_TEXT as description, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "ASS_PICKER_ID as assignedPickerId, "
                    + "PICK_PAL_CODE as pickPalletCode, "
                    + "PICK_CASE_CODE as pickCaseCode, "
                    + "STATUS_ID as statusId, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "PICK_CTD_BY as pickupCreatedBy, "
                    + "PICK_CTD_ON as pickupCreatedOn, "
                    + "PICK_UTD_BY as pickupUpdatedBy, "
                    + "PICK_UTD_ON as pickupUpdatedOn, "
                    + "PICK_CNF_BY as pickupConfirmedBy, "
                    + "PICK_CNF_ON as pickupConfirmedOn, "
                    + "PICK_REV_BY as pickupReversedBy, "
                    + "PICK_REV_ON as pickupReversedOn, "
                    + "INV_QTY as inventoryQuantity, "
                    + "PICK_CBM as pickedCbm, "
                    + "CBM_UNIT as cbmUnit, "
                    + "MFR_CODE as manufacturerCode, "
                    + "MFR_NAME as manufacturerName, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "PARTNER_ITEM_BARCODE as partnerItemBarcode, "
                    + "LEVEL_ID as levelId, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "VAR_QTY as varianceQuantity, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblpickupline";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "LANG_ID", searchPickupLine.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", searchPickupLine.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", searchPickupLine.getPlantId());
            ConditionUtils.addCondition(conditions, "WH_ID", searchPickupLine.getWarehouseId());
            ConditionUtils.addCondition(conditions, "PRE_OB_NO", searchPickupLine.getPreOutboundNo());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", searchPickupLine.getRefDocNumber());
            ConditionUtils.addCondition(conditions, "PARTNER_CODE", searchPickupLine.getPartnerCode());
//            ConditionUtils.addCondition(conditions, "OB_LINE_NO", searchPickupLine.getLineNumber());

            List<String> lineNumber = null;
            if (searchPickupLine.getLineNumber() != null) {
                lineNumber = searchPickupLine.getLineNumber().stream().map(String::valueOf).collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "OB_LINE_NO", lineNumber);

            ConditionUtils.addCondition(conditions, "ITM_CODE", searchPickupLine.getItemCode());
            ConditionUtils.addCondition(conditions, "PICK_HE_NO", searchPickupLine.getActualHeNo());
            ConditionUtils.addCondition(conditions, "PICK_ST_BIN", searchPickupLine.getPickedStorageBin());
            ConditionUtils.addCondition(conditions, "PICK_PACK_BARCODE", searchPickupLine.getPickedPackCode());
            ConditionUtils.addCondition(conditions, "ASS_PICKER_ID", searchPickupLine.getAssignedPickerId());
            ConditionUtils.addCondition(conditions, "LEVEL_ID", searchPickupLine.getLevelId());
            ConditionUtils.addCondition(conditions, "SALES_ORDER_NUMBER", searchPickupLine.getSalesOrderNumber());
            ConditionUtils.addCondition(conditions, "MFR_NAME", searchPickupLine.getManufacturerName());

            ConditionUtils.numericConditions(conditions, "OB_ORD_TYP_ID", searchPickupLine.getOutboundOrderTypeId());
            ConditionUtils.numericConditions(conditions, "STATUS_ID", searchPickupLine.getStatusId());

            ConditionUtils.addDateCondition(conditions, "PICK_CNF_ON",
                    searchPickupLine.getFromPickConfirmedOn(), searchPickupLine.getToPickConfirmedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000")
                    .option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PickupLine> encoder = Encoders.bean(PickupLine.class);
            Dataset<PickupLine> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PickupLine>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Pickup Lines Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }
        } catch (Exception e) {
            log.error("Find Pickup Lines Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchInventoryMovementV2
     * @return
     * @throws Exception
     */
    public List<InventoryMovementV2> findInventoryMovement(SearchInventoryMovementV2 searchInventoryMovementV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "MVT_TYP_ID as movementType, "
                    + "SUB_MVT_TYP_ID as submovementType, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "ITM_CODE as itemCode, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "MVT_DOC_NO as movementDocumentNo, "
                    + "MFR_PART as manufacturerName, "
                    + "ST_BIN as storageBin, "
                    + "STR_MTD as storageMethod, "
                    + "TEXT as description, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicator, "
                    + "MVT_QTY_VAL as movementQtyValue, "
                    + "MVT_QTY as movementQty, "
                    + "BAL_OH_QTY as balanceOHQty, "
                    + "MVT_UOM as inventoryUom, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "IM_CTD_BY as createdBy, "
                    + "IM_CTD_ON as createdOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "BARCODE_ID as barcodeId "
                    + "FROM tblinventorymovement";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", searchInventoryMovementV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "LANG_ID", searchInventoryMovementV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", searchInventoryMovementV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", searchInventoryMovementV2.getPlantId());
            ConditionUtils.addCondition(conditions, "ITM_CODE", searchInventoryMovementV2.getItemCode());
            ConditionUtils.addCondition(conditions, "PACK_BARCODE", searchInventoryMovementV2.getPackBarcodes());
            ConditionUtils.addCondition(conditions, "STR_NO", searchInventoryMovementV2.getBatchSerialNumber());
            ConditionUtils.addCondition(conditions, "MVT_DOC_NO", searchInventoryMovementV2.getMovementDocumentNo());

            ConditionUtils.numericConditions(conditions, "MVT_TYP_ID", searchInventoryMovementV2.getMovementType());
            ConditionUtils.numericConditions(conditions, "SUB_MVT_TYP_ID", searchInventoryMovementV2.getSubmovementType());

            ConditionUtils.addDateCondition(conditions, "IM_CTD_ON",
                    searchInventoryMovementV2.getFromCreatedOn(), searchInventoryMovementV2.getToCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000")
                    .option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InventoryMovementV2> encoder = Encoders.bean(InventoryMovementV2.class);
            Dataset<InventoryMovementV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InventoryMovementV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Inventory Movement Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }
        } catch (Exception e) {
            log.error("Find Inventory Movement Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchInhouseTransferLine
     * @return
     * @throws Exception
     */
    public List<InhouseTransferLine> findInhouseTransferLines(SearchInhouseTransferLine searchInhouseTransferLine) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "TR_NO as transferNumber, "
                    + "SRCE_ITM_CODE as sourceItemCode, "
                    + "SRCE_STCK_TYP_ID as sourceStockTypeId, "
                    + "SRCE_ST_BIN as sourceStorageBin, "
                    + "TGT_ITM_CODE as targetItemCode, "
                    + "TGT_STCK_TYP_ID as targetStockTypeId, "
                    + "TGT_ST_BIN as targetStorageBin, "
                    + "TR_ORD_QTY as transferOrderQty, "
                    + "TR_CNF_QTY as transferConfirmedQty, "
                    + "TR_UOM as transferUom, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "STATUS_ID as statusId, "
                    + "BARCODE_ID as barcodeId, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "REMARK as remarks, "
                    + "IT_CTD_BY as createdBy, "
                    + "IT_CTD_ON as createdOn, "
                    + "IT_CNF_BY as confirmedBy, "
                    + "IT_CNF_ON as confirmedOn, "
                    + "IT_UTD_BY as updatedBy, "
                    + "IT_UTD_ON as updatedOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "SRCE_STCK_TYP_TEXT as sourceStockTypeDescription, "
                    + "TGT_STCK_TYP_TEXT as targetStockTypeDescription, "
                    + "MFR_NAME as manufacturerName "
                    + "FROM tblinhousetransferline";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "LANG_ID", searchInhouseTransferLine.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", searchInhouseTransferLine.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", searchInhouseTransferLine.getPlantId());
            ConditionUtils.addCondition(conditions, "WH_ID", searchInhouseTransferLine.getWarehouseId());
            ConditionUtils.addCondition(conditions, "TR_NO", searchInhouseTransferLine.getTransferNumber());
            ConditionUtils.addCondition(conditions, "SRCE_ITM_CODE", searchInhouseTransferLine.getSourceItemCode());
//            ConditionUtils.addCondition(conditions, "SRCE_STCK_TYP_ID", searchInhouseTransferLine.getSourceStockTypeId());
            List<String> sourceStockTypeId = null;
            if (searchInhouseTransferLine.getSourceStockTypeId() != null) {
                sourceStockTypeId = searchInhouseTransferLine.getSourceStockTypeId().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "SRCE_STCK_TYP_ID", sourceStockTypeId);

            ConditionUtils.addCondition(conditions, "SRCE_ST_BIN", searchInhouseTransferLine.getSourceStorageBin());
            ConditionUtils.addCondition(conditions, "TGT_ITM_CODE", searchInhouseTransferLine.getTargetItemCode());
//            ConditionUtils.addCondition(conditions, "TGT_STCK_TYP_ID", searchInhouseTransferLine.getTargetStockTypeId());
            List<String> targetStockTypeId = null;
            if (searchInhouseTransferLine.getTargetStockTypeId() != null) {
                targetStockTypeId = searchInhouseTransferLine.getTargetStockTypeId().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "TGT_STCK_TYP_ID", targetStockTypeId);

            ConditionUtils.addCondition(conditions, "TGT_ST_BIN", searchInhouseTransferLine.getTargetStorageBin());
//            ConditionUtils.addCondition(conditions, "TR_CNF_QTY", searchInhouseTransferLine.getTransferConfirmedQty());
            List<String> transferConfirmedQty = null;
            if (searchInhouseTransferLine.getTransferConfirmedQty() != null) {
                transferConfirmedQty = searchInhouseTransferLine.getTransferConfirmedQty().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "TR_CNF_QTY", transferConfirmedQty);
            ConditionUtils.addCondition(conditions, "PACK_BARCODE", searchInhouseTransferLine.getPackBarcodes());
//            ConditionUtils.addCondition(conditions, "AVAILABLE_QTY", searchInhouseTransferLine.getAvailableQty());
            List<String> availableQty = null;
            if (searchInhouseTransferLine.getAvailableQty() != null) {
                availableQty = searchInhouseTransferLine.getAvailableQty().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "AVAILABLE_QTY", availableQty);
//            ConditionUtils.addCondition(conditions, "STATUS_ID", searchInhouseTransferLine.getStatusId());
            List<String> statusId = null;
            if (searchInhouseTransferLine.getStatusId() != null) {
                statusId = searchInhouseTransferLine.getStatusId().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
            }
            ConditionUtils.addCondition(conditions, "STATUS_ID", statusId);

            ConditionUtils.addCondition(conditions, "REMARK", searchInhouseTransferLine.getRemarks());
            ConditionUtils.addCondition(conditions, "IT_CTD_BY", searchInhouseTransferLine.getCreatedBy());
            ConditionUtils.addCondition(conditions, "IT_CNF_BY", searchInhouseTransferLine.getConfirmedBy());

            ConditionUtils.addDateCondition(conditions, "IT_CTD_ON",
                    searchInhouseTransferLine.getStartCreatedOn(), searchInhouseTransferLine.getEndCreatedOn());

            ConditionUtils.addDateCondition(conditions, "IT_CNF_ON",
                    searchInhouseTransferLine.getStartConfirmedOn(), searchInhouseTransferLine.getEndConfirmedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000")
                    .option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InhouseTransferLine> encoder = Encoders.bean(InhouseTransferLine.class);
            Dataset<InhouseTransferLine> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InhouseTransferLine>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Inhouse Transfer Lines Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }
        } catch (Exception e) {
            log.error("Find Inhouse Transfer Lines Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findInventoryV2
     * @return
     * @throws Exception
     */
    public List<InventoryV2> findInventoryV2(FindInventoryV2 findInventoryV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "MAX(INV_ID) as inventoryId, "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "ITM_CODE as itemCode, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "ST_BIN as storageBin, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "REF_ORD_NO as referenceOrderNo, "
                    + "STR_MTD as storageMethod, "
                    + "BIN_CL_ID as binClassId, "
                    + "TEXT as description, "
                    + "SUM(INV_QTY) as inventoryQuantity, "
                    + "SUM(ALLOC_QTY) as allocatedQuantity, "
                    + "INV_QTY as inventoryQuantity, "
                    + "ALLOC_QTY as allocatedQuantity, "
                    + "INV_UOM as inventoryUom, "
                    + "SUM(INV_QTY) + SUM(ALLOC_QTY) as referenceField4, "
                    + "MFR_DATE as manufacturerDate, "
                    + "EXP_DATE as expiryDate, "
                    + "IS_DELETED as deletionIndicator, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
//                + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IU_CTD_BY as createdBy, "
                    + "IU_CTD_ON as createdOn, "
                    + "UTD_BY as updatedBy, "
                    + "UTD_ON as updatedOn, "
                    + "MFR_CODE as manufacturerCode, "
                    + "BARCODE_ID as barcodeId, "
                    + "CBM as cbm, "
                    + "CBM_UNIT as cbmUnit, "
                    + "CBM_PER_QTY as cbmPerQuantity, "
                    + "MFR_NAME as manufacturerName, "
                    + "LEVEL_ID as levelId, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "REF_DOC_NO as referenceDocumentNo, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "STCK_TYP_TEXT as stockTypeDescription "
                    + "FROM tblinventory";

            List<String> conditions = new ArrayList<>();

            if (findInventoryV2.getWarehouseId() != null && !findInventoryV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findInventoryV2.getWarehouseId());
            }

            if (findInventoryV2.getPackBarcodes() != null && !findInventoryV2.getPackBarcodes().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PACK_BARCODE", findInventoryV2.getPackBarcodes());
            }

            if (findInventoryV2.getItemCode() != null && !findInventoryV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findInventoryV2.getItemCode());
            }

            if (findInventoryV2.getStorageBin() != null && !findInventoryV2.getStorageBin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ST_BIN", findInventoryV2.getStorageBin());
            }

            if (findInventoryV2.getStorageSectionId() != null && !findInventoryV2.getStorageSectionId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ST_SEC_ID", findInventoryV2.getStorageSectionId());
            }

            if (findInventoryV2.getStockTypeId() != null && !findInventoryV2.getStockTypeId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STCK_TYP_ID", findInventoryV2.getStockTypeId());
            }

            if (findInventoryV2.getSpecialStockIndicatorId() != null && !findInventoryV2.getSpecialStockIndicatorId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "SP_ST_IND_ID", findInventoryV2.getSpecialStockIndicatorId());
            }

            if (findInventoryV2.getBinClassId() != null && !findInventoryV2.getBinClassId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "BIN_CL_ID", findInventoryV2.getBinClassId());
            }

            if (findInventoryV2.getDescription() != null && !findInventoryV2.getDescription().isEmpty()) {
                ConditionUtils.addCondition(conditions, "TEXT", findInventoryV2.getDescription());
            }

            // V2 fields
            if (findInventoryV2.getLanguageId() != null && !findInventoryV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findInventoryV2.getLanguageId());
            }

            if (findInventoryV2.getCompanyCodeId() != null && !findInventoryV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findInventoryV2.getCompanyCodeId());
            }

            if (findInventoryV2.getPlantId() != null && !findInventoryV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findInventoryV2.getPlantId());
            }

            if (findInventoryV2.getBarcodeId() != null && !findInventoryV2.getBarcodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "BARCODE_ID", findInventoryV2.getBarcodeId());
            }

            if (findInventoryV2.getManufacturerCode() != null && !findInventoryV2.getManufacturerCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_CODE", findInventoryV2.getManufacturerCode());
            }

            if (findInventoryV2.getManufacturerName() != null && !findInventoryV2.getManufacturerName().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_NAME", findInventoryV2.getManufacturerName());
            }

            if (findInventoryV2.getReferenceDocumentNo() != null && !findInventoryV2.getReferenceDocumentNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findInventoryV2.getReferenceDocumentNo());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            sqlQuery += " GROUP BY itm_code, mfr_name, st_bin, "
                    + "LANG_ID, C_ID, PLANT_ID, WH_ID, PAL_CODE, CASE_CODE, PACK_BARCODE, "
                    + "VAR_ID, VAR_SUB_ID, STR_NO, STCK_TYP_ID, SP_ST_IND_ID, REF_ORD_NO, "
                    + "STR_MTD, BIN_CL_ID, TEXT, INV_UOM, MFR_DATE, EXP_DATE, IS_DELETED, "
                    + "REF_FIELD_1, REF_FIELD_2, REF_FIELD_3, REF_FIELD_5, REF_FIELD_6, "
                    + "REF_FIELD_7, REF_FIELD_8, REF_FIELD_9, REF_FIELD_10, IU_CTD_BY, "
                    + "IU_CTD_ON, UTD_BY, UTD_ON, MFR_CODE, BARCODE_ID, CBM, CBM_UNIT, "
                    + "CBM_PER_QTY, MFR_NAME, LEVEL_ID, ORIGIN, BRAND, REF_DOC_NO, "
                    + "C_TEXT, PLANT_TEXT, WH_TEXT, STATUS_TEXT, STCK_TYP_TEXT";

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InventoryV2> encoder = Encoders.bean(InventoryV2.class);
            Dataset<InventoryV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InventoryV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Inventory V2 Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Inventory V2 Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPutAwayLineV2
     * @return
     * @throws Exception
     */
    public List<PutAwayLineV2> findPutAwayLineV2(FindPutAwayLineV2 findPutAwayLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "GR_NO as goodsReceiptNo, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PA_NO as putAwayNumber, "
                    + "IB_LINE_NO as lineNo, "
                    + "ITM_CODE as itemCode, "
                    + "PROP_ST_BIN as proposedStorageBin, "
                    + "CNF_ST_BIN as confirmedStorageBin, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "PA_QTY as putAwayQuantity, "
                    + "PA_UOM as putAwayUom, "
                    + "PA_CNF_QTY as putawayConfirmedQty, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "ST_MTD as storageMethod, "
                    + "STR_NO as batchSerialNumber, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "REF_ORD_NO as referenceOrderNo, "
                    + "STATUS_ID as statusId, "
                    + "TEXT as description, "
                    + "SPEC_ACTUAL as specificationActual, "
                    + "VEN_CODE as vendorCode, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "HSN_CODE as hsnCode, "
                    + "ITM_BARCODE as itemBarcode, "
                    + "MFR_DATE as manufacturerDate, "
                    + "EXP_DATE as expiryDate, "
                    + "STR_QTY as storageQty, "
                    + "ST_TEMP as storageTemperature, "
                    + "ST_UOM as storageUom, "
                    + "QTY_TYPE as quantityType, "
                    + "PROP_HE_NO as proposedHandlingEquipment, "
                    + "ASS_USER_ID as assignedUserId, "
                    + "WRK_CTR_ID as workCenterId, "
                    + "PAWAY_HE_NO as putAwayHandlingEquipment, "
                    + "PAWAY_EMP_ID as putAwayEmployeeId, "
                    + "CREATE_REMARK as createRemarks, "
                    + "CNF_REMARK as cnfRemarks, "
                    + "IS_DELETED as deletionIndicator, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "PA_CTD_BY as createdBy, "
                    + "PA_CTD_ON as createdOn, "
                    + "PA_CNF_BY as confirmedBy, "
                    + "PA_CNF_ON as confirmedOn, "
                    + "PA_UTD_BY as updatedBy, "
                    + "PA_UTD_ON as updatedOn, "

                    // V2 fields
                    + "INV_QTY as inventoryQuantity, "
                    + "BARCODE_ID as barcodeId, "
                    + "MFR_CODE as manufacturerCode, "
                    + "MFR_NAME as manufacturerName, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "ORD_QTY as orderQty, "
                    + "CBM as cbm, "
                    + "CBM_UNIT as cbmUnit, "
                    + "CBM_QTY as cbmQuantity, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "PURCHASE_ORDER_NUMBER as purchaseOrderNumber, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "BRANCH_CODE as branchCode, "
                    + "TRANSFER_ORDER_NO as transferOrderNo, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "IS_COMPLETED as isCompleted "
                    + "FROM tblputawayline";

            List<String> conditions = new ArrayList<>();

            if (findPutAwayLineV2.getWarehouseId() != null && !findPutAwayLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findPutAwayLineV2.getWarehouseId());
            }

            if (findPutAwayLineV2.getGoodsReceiptNo() != null && !findPutAwayLineV2.getGoodsReceiptNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "GR_NO", findPutAwayLineV2.getGoodsReceiptNo());
            }

            if (findPutAwayLineV2.getPreInboundNo() != null && !findPutAwayLineV2.getPreInboundNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PRE_IB_NO", findPutAwayLineV2.getPreInboundNo());
            }

            if (findPutAwayLineV2.getRefDocNumber() != null && !findPutAwayLineV2.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPutAwayLineV2.getRefDocNumber());
            }

            if (findPutAwayLineV2.getPutAwayNumber() != null && !findPutAwayLineV2.getPutAwayNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PA_NO", findPutAwayLineV2.getPutAwayNumber());
            }

            if (findPutAwayLineV2.getLineNo() != null && !findPutAwayLineV2.getLineNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "IB_LINE_NO",
                        findPutAwayLineV2.getLineNo().stream().map(String::valueOf).collect(Collectors.toList()));
            }

            if (findPutAwayLineV2.getStatusId() != null && !findPutAwayLineV2.getStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", findPutAwayLineV2.getStatusId());
            }

            if (findPutAwayLineV2.getItemCode() != null && !findPutAwayLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findPutAwayLineV2.getItemCode());
            }

            if (findPutAwayLineV2.getProposedStorageBin() != null && !findPutAwayLineV2.getProposedStorageBin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PROP_ST_BIN", findPutAwayLineV2.getProposedStorageBin());
            }

            if (findPutAwayLineV2.getConfirmedStorageBin() != null && !findPutAwayLineV2.getConfirmedStorageBin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CNF_ST_BIN", findPutAwayLineV2.getConfirmedStorageBin());
            }

            if (findPutAwayLineV2.getPackBarCodes() != null && !findPutAwayLineV2.getPackBarCodes().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PACK_BARCODE", findPutAwayLineV2.getPackBarCodes());
            }

            if (findPutAwayLineV2.getFromConfirmedDate() != null || findPutAwayLineV2.getToConfirmedDate() != null) {
                ConditionUtils.addDateCondition(conditions, "PA_CNF_ON",
                        findPutAwayLineV2.getFromConfirmedDate(), findPutAwayLineV2.getToConfirmedDate());
            }

            if (findPutAwayLineV2.getFromCreatedDate() != null || findPutAwayLineV2.getToCreatedDate() != null) {
                ConditionUtils.addDateCondition(conditions, "PA_CTD_ON",
                        findPutAwayLineV2.getFromCreatedDate(), findPutAwayLineV2.getToCreatedDate());
            }

            // V2 fields
            if (findPutAwayLineV2.getLanguageId() != null && !findPutAwayLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findPutAwayLineV2.getLanguageId());
            }

            if (findPutAwayLineV2.getCompanyCodeId() != null && !findPutAwayLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findPutAwayLineV2.getCompanyCodeId());
            }

            if (findPutAwayLineV2.getPlantId() != null && !findPutAwayLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findPutAwayLineV2.getPlantId());
            }

            if (findPutAwayLineV2.getBarcodeId() != null && !findPutAwayLineV2.getBarcodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "BARCODE_ID", findPutAwayLineV2.getBarcodeId());
            }

            if (findPutAwayLineV2.getManufacturerCode() != null && !findPutAwayLineV2.getManufacturerCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_CODE", findPutAwayLineV2.getManufacturerCode());
            }

            if (findPutAwayLineV2.getManufacturerName() != null && !findPutAwayLineV2.getManufacturerName().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_NAME", findPutAwayLineV2.getManufacturerName());
            }

            if (findPutAwayLineV2.getOrigin() != null && !findPutAwayLineV2.getOrigin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ORIGIN", findPutAwayLineV2.getOrigin());
            }

            if (findPutAwayLineV2.getBrand() != null && !findPutAwayLineV2.getBrand().isEmpty()) {
                ConditionUtils.addCondition(conditions, "BRAND", findPutAwayLineV2.getBrand());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PutAwayLineV2> encoder = Encoders.bean(PutAwayLineV2.class);
            Dataset<PutAwayLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PutAwayLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Put Away Line V2 Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Put Away Line V2 Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPeriodicHeaderV2
     * @return
     * @throws Exception
     */
    public List<PeriodicHeaderV2> findPeriodicHeaderV2(FindPeriodicHeaderV2 findPeriodicHeaderV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "CC_TYP_ID as cycleCountTypeId, "
                    + "CC_NO as cycleCountNo, "
                    + "STATUS_ID as statusId, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "CC_CTD_BY as createdBy, "
                    + "CC_CTD_ON as createdOn, "
                    + "CC_CNT_BY as countedBy, "
                    + "CC_CNT_ON as countedOn, "
                    + "CC_CNF_BY as confirmedBy, "
                    + "CC_CNF_ON as confirmedOn, "

                    // V2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "REF_CC_NO as referenceCycleCountNo "
                    + "FROM tblperiodicheader";

            List<String> conditions = new ArrayList<>();

            if (findPeriodicHeaderV2.getWarehouseId() != null && !findPeriodicHeaderV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findPeriodicHeaderV2.getWarehouseId());
            }

            if (findPeriodicHeaderV2.getCycleCountTypeId() != null && !findPeriodicHeaderV2.getCycleCountTypeId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "CC_TYP_ID", findPeriodicHeaderV2.getCycleCountTypeId());
            }

            if (findPeriodicHeaderV2.getCycleCountNo() != null && !findPeriodicHeaderV2.getCycleCountNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CC_NO", findPeriodicHeaderV2.getCycleCountNo());
            }

            if (findPeriodicHeaderV2.getHeaderStatusId() != null && !findPeriodicHeaderV2.getHeaderStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", findPeriodicHeaderV2.getHeaderStatusId());
            }

            if (findPeriodicHeaderV2.getCreatedBy() != null && !findPeriodicHeaderV2.getCreatedBy().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CC_CTD_BY", findPeriodicHeaderV2.getCreatedBy());
            }

            if (findPeriodicHeaderV2.getStartCreatedOn() != null || findPeriodicHeaderV2.getEndCreatedOn() != null) {
                ConditionUtils.addDateCondition(conditions, "CC_CTD_ON",
                        findPeriodicHeaderV2.getStartCreatedOn(), findPeriodicHeaderV2.getEndCreatedOn());
            }

            // V2 fields
            if (findPeriodicHeaderV2.getLanguageId() != null && !findPeriodicHeaderV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findPeriodicHeaderV2.getLanguageId());
            }

            if (findPeriodicHeaderV2.getCompanyCodeId() != null && !findPeriodicHeaderV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findPeriodicHeaderV2.getCompanyCodeId());
            }

            if (findPeriodicHeaderV2.getPlantId() != null && !findPeriodicHeaderV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findPeriodicHeaderV2.getPlantId());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PeriodicHeaderV2> encoder = Encoders.bean(PeriodicHeaderV2.class);
            Dataset<PeriodicHeaderV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PeriodicHeaderV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Periodic Header V2 Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Periodic Header V2 Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchPerpetualHeaderV2
     * @return
     * @throws Exception
     */
    public List<PerpetualHeader> findPerpetualHeader(SearchPerpetualHeaderV2 searchPerpetualHeaderV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "CC_TYP_ID as cycleCountTypeId, "
                    + "CC_NO as cycleCountNo, "
                    + "MVT_TYP_ID as movementTypeId, "
                    + "SUB_MVT_TYP_ID as subMovementTypeId, "
                    + "STATUS_ID as statusId, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "CC_CTD_BY as createdBy, "
                    + "CC_CTD_ON as createdOn, "
                    + "CC_CNT_BY as countedBy, "
                    + "CC_CNT_ON as countedOn, "
                    + "CC_CNF_BY as confirmedBy, "
                    + "CC_CNF_ON as confirmedOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "REF_CC_NO as referenceCycleCountNo "
                    + "FROM tblperpetualheader";

            List<String> conditions = new ArrayList<>();

            if (searchPerpetualHeaderV2.getLanguageId() != null && !searchPerpetualHeaderV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", searchPerpetualHeaderV2.getLanguageId());
            }

            if (searchPerpetualHeaderV2.getCompanyCodeId() != null && !searchPerpetualHeaderV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", searchPerpetualHeaderV2.getCompanyCodeId());
            }

            if (searchPerpetualHeaderV2.getPlantId() != null && !searchPerpetualHeaderV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", searchPerpetualHeaderV2.getPlantId());
            }

            if (searchPerpetualHeaderV2.getWarehouseId() != null && !searchPerpetualHeaderV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", searchPerpetualHeaderV2.getWarehouseId());
            }

            if (searchPerpetualHeaderV2.getCycleCountTypeId() != null && !searchPerpetualHeaderV2.getCycleCountTypeId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "CC_TYP_ID", searchPerpetualHeaderV2.getCycleCountTypeId());
            }

            if (searchPerpetualHeaderV2.getCycleCountNo() != null && !searchPerpetualHeaderV2.getCycleCountNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CC_NO", searchPerpetualHeaderV2.getCycleCountNo());
            }

//            if (searchPerpetualHeaderV2.getMovementTypeId() != null && !searchPerpetualHeaderV2.getMovementTypeId().isEmpty()) {
//                ConditionUtils.addCondition(conditions, "PARTNER_CODE", searchPerpetualHeaderV2.getMovementTypeId());
//            }
            if (searchPerpetualHeaderV2.getMovementTypeId() != null && !searchPerpetualHeaderV2.getMovementTypeId().isEmpty()) {
                List<String> movementTypeIdString = searchPerpetualHeaderV2.getMovementTypeId().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "PARTNER_CODE", movementTypeIdString);
            }

//            if (searchPerpetualHeaderV2.getSubMovementTypeId() != null && !searchPerpetualHeaderV2.getSubMovementTypeId().isEmpty()) {
//                ConditionUtils.addCondition(conditions, "SUB_MVT_TYP_ID", searchPerpetualHeaderV2.getSubMovementTypeId());
//            }
            if (searchPerpetualHeaderV2.getSubMovementTypeId() != null && !searchPerpetualHeaderV2.getSubMovementTypeId().isEmpty()) {
                List<String> subMovementTypeIdString = searchPerpetualHeaderV2.getSubMovementTypeId().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "SUB_MVT_TYP_ID", subMovementTypeIdString);
            }

            if (searchPerpetualHeaderV2.getStatusId() != null && !searchPerpetualHeaderV2.getStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", searchPerpetualHeaderV2.getStatusId());
            }

            if (searchPerpetualHeaderV2.getCreatedBy() != null && !searchPerpetualHeaderV2.getCreatedBy().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CC_CTD_BY", searchPerpetualHeaderV2.getCreatedBy());
            }

            if (searchPerpetualHeaderV2.getStartCreatedOn() != null || searchPerpetualHeaderV2.getEndCreatedOn() != null) {
                ConditionUtils.addDateCondition(conditions, "CC_CTD_ON",
                        searchPerpetualHeaderV2.getStartCreatedOn(), searchPerpetualHeaderV2.getEndCreatedOn());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PerpetualHeader> encoder = Encoders.bean(PerpetualHeader.class);
            Dataset<PerpetualHeader> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PerpetualHeader>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Perpetual Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Perpetual Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findInboundLineV2
     * @return
     * @throws Exception
     */
    public List<InboundLineV2> findInboundLineV2(FindInboundLineV2 findInboundLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "REF_DOC_NO as refDocNumber, "
                    + "IB_LINE_NO as lineNo, "
                    + "ITM_CODE as itemCode, "
                    + "ORD_QTY as orderQty, "
                    + "ACCEPT_QTY as acceptedQty, "
                    + "DAMAGE_QTY as damageQty, "
                    + "VAR_QTY as varianceQty, "
                    + "TEXT as description, "
                    + "CTD_ON as createdOn, "
                    + "IB_CNF_ON as confirmedOn, "

                    // V2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MFR_NAME as manufacturerName, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "SOURCE_BRANCH_CODE as sourceBranchCode, "
                    + "SOURCE_COMPANY_CODE as sourceCompanyCode "
                    + "FROM tblinboundline";

            List<String> conditions = new ArrayList<>();

            if (findInboundLineV2.getWarehouseId() != null && !findInboundLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findInboundLineV2.getWarehouseId());
            }

            if (findInboundLineV2.getReferenceField1() != null && !findInboundLineV2.getReferenceField1().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_FIELD_1", findInboundLineV2.getReferenceField1());
            }

            if (findInboundLineV2.getStatusId() != null && !findInboundLineV2.getStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", findInboundLineV2.getStatusId());
            }

            if (findInboundLineV2.getItemCode() != null && !findInboundLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findInboundLineV2.getItemCode());
            }

            if (findInboundLineV2.getManufacturerPartNo() != null && !findInboundLineV2.getManufacturerPartNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_PART", findInboundLineV2.getManufacturerPartNo());
            }

            if (findInboundLineV2.getRefDocNumber() != null && !findInboundLineV2.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findInboundLineV2.getRefDocNumber());
            }

            if (findInboundLineV2.getStartConfirmedOn() != null || findInboundLineV2.getEndConfirmedOn() != null) {
                ConditionUtils.addDateCondition(conditions, "IB_CNF_ON",
                        findInboundLineV2.getStartConfirmedOn(), findInboundLineV2.getEndConfirmedOn());
            }

            if (findInboundLineV2.getStartCreatedOn() != null || findInboundLineV2.getEndCreatedOn() != null) {
                ConditionUtils.addDateCondition(conditions, "CTD_ON",
                        findInboundLineV2.getStartCreatedOn(), findInboundLineV2.getEndCreatedOn());
            }

            // V2 fields
            if (findInboundLineV2.getLanguageId() != null && !findInboundLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findInboundLineV2.getLanguageId());
            }

            if (findInboundLineV2.getCompanyCodeId() != null && !findInboundLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findInboundLineV2.getCompanyCodeId());
            }

            if (findInboundLineV2.getPlantId() != null && !findInboundLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findInboundLineV2.getPlantId());
            }

            if (findInboundLineV2.getSourceBranchCode() != null && !findInboundLineV2.getSourceBranchCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "SOURCE_BRANCH_CODE", findInboundLineV2.getSourceBranchCode());
            }

            if (findInboundLineV2.getSourceCompanyCode() != null && !findInboundLineV2.getSourceCompanyCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "SOURCE_COMPANY_CODE", findInboundLineV2.getSourceCompanyCode());
            }

            if (findInboundLineV2.getManufactureName() != null && !findInboundLineV2.getManufactureName().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_NAME", findInboundLineV2.getManufactureName());
            }

            if (findInboundLineV2.getInboundOrderTypeId() != null && !findInboundLineV2.getInboundOrderTypeId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", findInboundLineV2.getInboundOrderTypeId());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InboundLineV2> encoder = Encoders.bean(InboundLineV2.class);
            Dataset<InboundLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InboundLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Inbound Line V2 Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Inbound Line V2 Spark Exception", e);
            throw e;
        }
    }

    /**
     * @return
     * @throws Exception
     */
    public List<InhouseTransferHeader> getAllInhouseTransferHeader() throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "TR_NO as transferNumber, "
                    + "TR_TYP_ID as transferTypeId, "
                    + "TR_MTD as transferMethod, "
                    + "STATUS_ID as statusId, "
                    + "REMARK as remarks, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "IT_CTD_BY as createdBy, "
                    + "IT_CTD_ON as createdOn, "
                    + "IT_UTD_BY as updatedBy, "
                    + "IT_UTD_ON as updatedOn, "
                    + "MFR_NAME as manufacturerName "
                    + "FROM tblinhousetransferheader";

            sqlQuery += " WHERE IS_DELETED = 0";

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InhouseTransferHeader> encoder = Encoders.bean(InhouseTransferHeader.class);
            Dataset<InhouseTransferHeader> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InhouseTransferHeader>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Get All Inhouse Transfer Header Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Get All Inhouse Transfer Header Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findStockReport
     * @return
     * @throws Exception
     */
    public List<StockReport> getStockReport(FindStockReport findStockReport) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "ITM_CODE as itemCode, "
                    + "MFR_CODE as manufacturerSKU, "
                    + "INV_QTY as onHandQty, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "BARCODE_ID as barcodeId, "
                    + "MFR_NAME as manufacturerName "
                    + "FROM tblinventory";

            List<String> conditions = new ArrayList<>();

            if (findStockReport.getLanguageId() != null && !findStockReport.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findStockReport.getLanguageId());
            }

            if (findStockReport.getCompanyCodeId() != null && !findStockReport.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findStockReport.getCompanyCodeId());
            }

            if (findStockReport.getPlantId() != null && !findStockReport.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findStockReport.getPlantId());
            }

            if (findStockReport.getWarehouseId() != null && !findStockReport.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findStockReport.getWarehouseId());
            }

            if (findStockReport.getItemCode() != null && !findStockReport.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findStockReport.getItemCode());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<StockReport> encoder = Encoders.bean(StockReport.class);
            Dataset<StockReport> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<StockReport>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Get Stock Report Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Get Stock Report Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchOrderStatusReport
     * @return
     * @throws Exception
     */
    public List<OrderStatusReport> findOrderStatusReport(SearchOrderStatusReport searchOrderStatusReport) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "DLV_CNF_ON as deliveryConfirmedOn, "
                    + "REF_DOC_NO as soNumber, "
                    + "DLV_ORD_NO as doNumber, "
                    + "PARTNER_CODE as customerCode, "
                    + "PARTNER_NM as customerName, "
                    + "ITM_CODE as sku, "
                    + "ITEM_TEXT as skuDescription, "
                    + "ORD_QTY as orderedQty, "
                    + "DLV_QTY as deliveredQty, "
                    + "REF_DOC_DATE as orderReceivedDate, "
                    + "REQ_DEL_DATE as expectedDeliveryDate, "
//                + " as percentageOfDelivered, "
                    + "STATUS_ID as statusId, "
                    + "ORDER_TYPE as orderType, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "ITM_CODE as itemCode, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "(DLV_QTY / ORD_QTY) * 100 as percentageOfDelivered "
                    + "FROM tbloutboundline";

            List<String> conditions = new ArrayList<>();

            if (searchOrderStatusReport.getStatusId() != null && !searchOrderStatusReport.getStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", searchOrderStatusReport.getStatusId());
            }

            if (searchOrderStatusReport.getLanguageId() != null && !searchOrderStatusReport.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", searchOrderStatusReport.getLanguageId());
            }

            if (searchOrderStatusReport.getCompanyCodeId() != null && !searchOrderStatusReport.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", searchOrderStatusReport.getCompanyCodeId());
            }

            if (searchOrderStatusReport.getPlantId() != null && !searchOrderStatusReport.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", searchOrderStatusReport.getPlantId());
            }

            if (searchOrderStatusReport.getWarehouseId() != null && !searchOrderStatusReport.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", searchOrderStatusReport.getWarehouseId());
            }

            if (searchOrderStatusReport.getPartnerCode() != null && !searchOrderStatusReport.getPartnerCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PARTNER_CODE", searchOrderStatusReport.getPartnerCode());
            }

            if (searchOrderStatusReport.getRefDocNumber() != null && !searchOrderStatusReport.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", searchOrderStatusReport.getRefDocNumber());
            }

            if (searchOrderStatusReport.getOrderType() != null && !searchOrderStatusReport.getOrderType().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_FIELD_1", searchOrderStatusReport.getOrderType());
            }

//        if (searchOrderStatusReport.getCustomerCode() != null && !searchOrderStatusReport.getCustomerCode().isEmpty()) {
//            ConditionUtils.addCondition(conditions, "", searchOrderStatusReport.getCustomerCode());
//        }

//        if (searchOrderStatusReport.getOrderNumber() != null && !searchOrderStatusReport.getOrderNumber().isEmpty()) {
//            ConditionUtils.addCondition(conditions, "", searchOrderStatusReport.getOrderNumber());
//        }

            if (searchOrderStatusReport.getItemCode() != null && !searchOrderStatusReport.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", searchOrderStatusReport.getItemCode());
            }

            if (searchOrderStatusReport.getFromDeliveryDate() != null || searchOrderStatusReport.getToDeliveryDate() != null) {
                ConditionUtils.addDateCondition(conditions, "DLV_CNF_ON",
                        searchOrderStatusReport.getFromDeliveryDate(), searchOrderStatusReport.getToDeliveryDate());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<OrderStatusReport> encoder = Encoders.bean(OrderStatusReport.class);
            Dataset<OrderStatusReport> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<OrderStatusReport>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Order Status Report Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Order Status Report Spark Exception", e);
            throw e;
        }
    }

    /**
     * @param searchPerpetualLineV2
     * @return
     * @throws Exception
     */
    public List<PerpetualLineV2> findPerpetualLine(SearchPerpetualLineV2 searchPerpetualLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "CC_NO as cycleCountNo, "
                    + "ST_BIN as storageBin, "
                    + "ITM_CODE as itemCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "ITM_DESC as itemDesc, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicator, "
                    + "ST_SEC_ID as storageSectionId, "
                    + "INV_QTY as inventoryQuantity, "
                    + "INV_UOM as inventoryUom, "
                    + "CTD_QTY as countedQty, "
                    + "VAR_QTY as varianceQty, "
                    + "COUNTER_ID as cycleCounterId, "
                    + "COUNTER_NM as cycleCounterName, "
                    + "STATUS_ID as statusId, "
                    + "ACTION as cycleCountAction, "
                    + "REF_NO as referenceNo, "
                    + "APP_PROCESS_ID as approvalProcessId, "
                    + "APP_LVL as approvalLevel, "
                    + "APP_CODE as approverCode, "
                    + "APP_STATUS as approvalStatus, "
                    + "REMARK as remarks, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "CC_CTD_BY as createdBy, "
                    + "CC_CTD_ON as createdOn, "
                    + "CC_CNF_BY as confirmedBy, "
                    + "CC_CNF_ON as confirmedOn, "
                    + "CC_CNT_BY as countedBy, "
                    + "CC_CNT_ON as countedOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MFR_NAME as manufacturerName, "
                    + "MFR_CODE as manufacturerCode, "
                    + "PARTNER_ITEM_BARCODE as barcodeId, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "FROZEN_QTY as frozenQty, "
                    + "IB_QTY as inboundQuantity, "
                    + "OB_QTY as outboundQuantity, "
                    + "FIRST_CTD_QTY as firstCountedQty, "
                    + "SECOND_CTD_QTY as secondCountedQty "
                    + "FROM tblperpetualline";

            List<String> conditions = new ArrayList<>();

            if (searchPerpetualLineV2.getLanguageId() != null && !searchPerpetualLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", searchPerpetualLineV2.getLanguageId());
            }

            if (searchPerpetualLineV2.getCompanyCodeId() != null && !searchPerpetualLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", searchPerpetualLineV2.getCompanyCodeId());
            }

            if (searchPerpetualLineV2.getPlantId() != null && !searchPerpetualLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", searchPerpetualLineV2.getPlantId());
            }

            if (searchPerpetualLineV2.getWarehouseId() != null && !searchPerpetualLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", searchPerpetualLineV2.getWarehouseId());
            }

            if (searchPerpetualLineV2.getCycleCountNo() != null && !searchPerpetualLineV2.getCycleCountNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CC_NO", searchPerpetualLineV2.getCycleCountNo());
            }

            if (searchPerpetualLineV2.getLineStatusId() != null && !searchPerpetualLineV2.getLineStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", searchPerpetualLineV2.getLineStatusId());
            }

            if (searchPerpetualLineV2.getCycleCounterId() != null && !searchPerpetualLineV2.getCycleCounterId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "COUNTER_ID", searchPerpetualLineV2.getCycleCounterId());
            }

            if (searchPerpetualLineV2.getItemCode() != null && !searchPerpetualLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", searchPerpetualLineV2.getItemCode());
            }

            if (searchPerpetualLineV2.getStorageBin() != null && !searchPerpetualLineV2.getStorageBin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ST_BIN", searchPerpetualLineV2.getStorageBin());
            }

            if (searchPerpetualLineV2.getPackBarcodes() != null && !searchPerpetualLineV2.getPackBarcodes().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PACK_BARCODE", searchPerpetualLineV2.getPackBarcodes());
            }

            if (searchPerpetualLineV2.getStartCreatedOn() != null || searchPerpetualLineV2.getEndCreatedOn() != null) {
                ConditionUtils.addDateCondition(conditions, "CC_CTD_ON",
                        searchPerpetualLineV2.getStartCreatedOn(), searchPerpetualLineV2.getEndCreatedOn());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PerpetualLineV2> encoder = Encoders.bean(PerpetualLineV2.class);
            Dataset<PerpetualLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PerpetualLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Perpetual Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Perpetual Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPeriodicLineV2
     * @return
     * @throws Exception
     */
    public List<PeriodicLineV2> findPeriodicLine(FindPeriodicLineV2 findPeriodicLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "CC_NO as cycleCountNo, "
                    + "ST_BIN as storageBin, "
                    + "ITM_CODE as itemCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicator, "
                    + "INV_QTY as inventoryQuantity, "
                    + "INV_UOM as inventoryUom, "
                    + "CTD_QTY as countedQty, "
                    + "VAR_QTY as varianceQty, "
                    + "COUNTER_ID as cycleCounterId, "
                    + "COUNTER_NM as cycleCounterName, "
                    + "STATUS_ID as statusId, "
                    + "ACTION as cycleCountAction, "
                    + "REF_NO as referenceNo, "
                    + "APP_PROCESS_ID as approvalProcessId, "
                    + "APP_LVL as approvalLevel, "
                    + "APP_CODE as approverCode, "
                    + "APP_STATUS as approvalStatus, "
                    + "REMARK as remarks, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "CC_CTD_BY as createdBy, "
                    + "CC_CTD_ON as createdOn, "
                    + "CC_CNF_BY as confirmedBy, "
                    + "CC_CNF_ON as confirmedOn, "
                    + "CC_CNT_BY as countedBy, "
                    + "CC_CNT_ON as countedOn, "

                    // V2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MFR_NAME as manufacturerName, "
                    + "PARTNER_ITEM_BARCODE as barcodeId, "
                    + "ITM_TEXT as itemDesc, "
                    + "ST_SEC_ID as storageSectionId, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "MFR_CODE as manufacturerCode, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "FROZEN_QTY as frozenQty, "
                    + "IB_QTY as inboundQuantity, "
                    + "OB_QTY as outboundQuantity, "
                    + "FIRST_CTD_QTY as firstCountedQty, "
                    + "SECOND_CTD_QTY as secondCountedQty "
                    + "FROM tblperiodicline";

            List<String> conditions = new ArrayList<>();

            if (findPeriodicLineV2.getLanguageId() != null && !findPeriodicLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findPeriodicLineV2.getLanguageId());
            }

            if (findPeriodicLineV2.getCompanyCode() != null && !findPeriodicLineV2.getCompanyCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findPeriodicLineV2.getCompanyCode());
            }

            if (findPeriodicLineV2.getPlantId() != null && !findPeriodicLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findPeriodicLineV2.getPlantId());
            }

            if (findPeriodicLineV2.getWarehouseId() != null && !findPeriodicLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findPeriodicLineV2.getWarehouseId());
            }

            if (findPeriodicLineV2.getCycleCountNo() != null && !findPeriodicLineV2.getCycleCountNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CC_NO", findPeriodicLineV2.getCycleCountNo());
            }

            if (findPeriodicLineV2.getLineStatusId() != null && !findPeriodicLineV2.getLineStatusId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", findPeriodicLineV2.getLineStatusId());
            }

            if (findPeriodicLineV2.getCycleCounterId() != null && !findPeriodicLineV2.getCycleCounterId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "COUNTER_ID", findPeriodicLineV2.getCycleCounterId());
            }

            if (findPeriodicLineV2.getItemCode() != null && !findPeriodicLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findPeriodicLineV2.getItemCode());
            }

            if (findPeriodicLineV2.getStorageBin() != null && !findPeriodicLineV2.getStorageBin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ST_BIN", findPeriodicLineV2.getStorageBin());
            }

            if (findPeriodicLineV2.getPackBarcodes() != null && !findPeriodicLineV2.getPackBarcodes().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PACK_BARCODE", findPeriodicLineV2.getPackBarcodes());
            }

            if (findPeriodicLineV2.getStockTypeId() != null && !findPeriodicLineV2.getStockTypeId().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STCK_TYP_ID", findPeriodicLineV2.getStockTypeId());
            }

            if (findPeriodicLineV2.getReferenceField9() != null && !findPeriodicLineV2.getReferenceField9().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_FIELD_9", findPeriodicLineV2.getReferenceField9());
            }

            if (findPeriodicLineV2.getReferenceField10() != null && !findPeriodicLineV2.getReferenceField10().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_FIELD_10", findPeriodicLineV2.getReferenceField10());
            }

            if (findPeriodicLineV2.getManufactureName() != null && !findPeriodicLineV2.getManufactureName().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_NAME", findPeriodicLineV2.getManufactureName());
            }

            if (findPeriodicLineV2.getStartCreatedOn() != null || findPeriodicLineV2.getEndCreatedOn() != null) {
                ConditionUtils.addDateCondition(conditions, "CC_CTD_ON",
                        findPeriodicLineV2.getStartCreatedOn(), findPeriodicLineV2.getEndCreatedOn());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PeriodicLineV2> encoder = Encoders.bean(PeriodicLineV2.class);
            Dataset<PeriodicLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PeriodicLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Periodic Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Periodic Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPreOutBoundLineV2
     * @return
     * @throws Exception
     */
    public List<PreOutBoundLineV2> findPreOutBoundLine(FindPreOutBoundLineV2 findPreOutBoundLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "PARTNER_CODE as partnerCode, "
                    + "OB_LINE_NO as lineNumber, "
                    + "ITM_CODE as itemCode, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STATUS_ID as statusId, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "TEXT as description, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "HSN_CODE as hsnCode, "
                    + "ITM_BARCODE as itemBarcode, "
                    + "ORD_QTY as orderQty, "
                    + "ORD_UOM as orderUom, "
                    + "REQ_DEL_DATE as requiredDeliveryDate, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "PRE_OB_CTD_BY as createdBy, "
                    + "PRE_OB_CTD_ON as createdOn, "
                    + "PRE_OB_UTD_BY as countedBy, "
                    + "PRE_OB_UTD_ON as countedOn, "
                    + "PRE_OB_UTD_BY as updatedBy, "
                    + "PRE_OB_UTD_ON as updatedOn, "
                    + "MFR_CODE as manufacturerCode, "
                    + "MFR_NAME as manufacturerName, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TRANSFER_ORDER_NO as transferOrderNo, "
                    + "RET_ORDER_NO as returnOrderNo, "
                    + "IS_COMPLETED as isCompleted, "
                    + "IS_CANCELLED as isCancelled, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblpreoutboundline";

            List<String> conditions = new ArrayList<>();

            if (findPreOutBoundLineV2.getWarehouseId() != null && !findPreOutBoundLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findPreOutBoundLineV2.getWarehouseId());
            }

            if (findPreOutBoundLineV2.getLanguageId() != null && !findPreOutBoundLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findPreOutBoundLineV2.getLanguageId());
            }

            if (findPreOutBoundLineV2.getCompanyCodeId() != null && !findPreOutBoundLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findPreOutBoundLineV2.getCompanyCodeId());
            }

            if (findPreOutBoundLineV2.getPlantId() != null && !findPreOutBoundLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findPreOutBoundLineV2.getPlantId());
            }

            if (findPreOutBoundLineV2.getRefDocNumber() != null && !findPreOutBoundLineV2.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPreOutBoundLineV2.getRefDocNumber());
            }

            if (findPreOutBoundLineV2.getPreOutboundNo() != null && !findPreOutBoundLineV2.getPreOutboundNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PRE_OB_NO", findPreOutBoundLineV2.getPreOutboundNo());
            }

            if (findPreOutBoundLineV2.getLineNumber() != null && !findPreOutBoundLineV2.getLineNumber().isEmpty()) {
                ConditionUtils.numericConditions(conditions, "STATUS_ID", findPreOutBoundLineV2.getLineNumber());
            }

            if (findPreOutBoundLineV2.getItemCode() != null && !findPreOutBoundLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findPreOutBoundLineV2.getItemCode());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PreOutBoundLineV2> encoder = Encoders.bean(PreOutBoundLineV2.class);
            Dataset<PreOutBoundLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PreOutBoundLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Pre Outbound Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Pre Outbound Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findStagingLineV2
     * @return
     * @throws Exception
     */
    public List<StagingLineV2> findStagingLineV2(FindStagingLineV2 findStagingLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "STG_NO as stagingNo, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "IB_LINE_NO as [lineNo], "
                    + "ITM_CODE as itemCode, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "ST_MTD as storageMethod, "
                    + "STATUS_ID as statusId, "
                    + "PARTNER_CODE as businessPartnerCode, "
                    + "CONT_NO as containerNo, "
                    + "INV_NO as invoiceNo, "
                    + "ORD_QTY as orderQty, "
                    + "ORD_UOM as orderUom, "
                    + "ITM_PAL_QTY as itemQtyPerPallet, "
                    + "ITM_CASE_QTY as itemQtyPerCase, "
                    + "ASS_USER_ID as assignedUserId, "
                    + "ITEM_TEXT as itemDescription, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "HSN_CODE as hsnCode, "
                    + "VAR_TYP as variantType, "
                    + "SPEC_ACTUAL as specificationActual, "
                    + "ITM_BARCODE as itemBarcode, "
                    + "REF_ORD_NO as referenceOrderNo, "
                    + "REF_ORD_QTY as referenceOrderQty, "
                    + "CROSS_DOCK_ALLOC_QTY as crossDockAllocationQty, "
                    + "REMARK as remarks, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "ST_CTD_BY as createdBy, "
                    + "ST_CTD_ON as createdOn, "
                    + "ST_UTD_BY as updatedBy, "
                    + "ST_UTD_ON as updatedOn, "
                    + "ST_CNF_BY as confirmedBy, "
                    + "ST_CNF_ON as confirmedOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "INV_QTY as inventoryQuantity, "
                    + "MFR_CODE as manufacturerCode, "
                    + "MFR_NAME as manufacturerName, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "PARTNER_ITEM_BARCODE as partner_item_barcode, "
                    + "REC_ACCEPT_QTY as rec_accept_qty, "
                    + "REC_DAMAGE_QTY as rec_damage_qty, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "PURCHASE_ORDER_NUMBER as purchaseOrderNumber, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "BRANCH_CODE as branchCode, "
                    + "TRANSFER_ORDER_NO as transferOrderNo, "
                    + "SOURCE_BRANCH_CODE as sourceBranchCode, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "IS_COMPLETED as isCompleted "
                    + "FROM tblstagingline";

            List<String> conditions = new ArrayList<>();

            if (findStagingLineV2.getLanguageId() != null && !findStagingLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findStagingLineV2.getLanguageId());
            }

            if (findStagingLineV2.getCompanyCodeId() != null && !findStagingLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findStagingLineV2.getCompanyCodeId());
            }

            if (findStagingLineV2.getPlantId() != null && !findStagingLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findStagingLineV2.getPlantId());
            }

            if (findStagingLineV2.getWarehouseId() != null && !findStagingLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findStagingLineV2.getWarehouseId());
            }

            if (findStagingLineV2.getManufacturerCode() != null && !findStagingLineV2.getManufacturerCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_CODE", findStagingLineV2.getManufacturerCode());
            }

            if (findStagingLineV2.getManufacturerName() != null && !findStagingLineV2.getManufacturerName().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_NAME", findStagingLineV2.getManufacturerName());
            }

            if (findStagingLineV2.getOrigin() != null && !findStagingLineV2.getOrigin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ORIGIN", findStagingLineV2.getOrigin());
            }

            if (findStagingLineV2.getBrand() != null && !findStagingLineV2.getBrand().isEmpty()) {
                ConditionUtils.addCondition(conditions, "BRAND", findStagingLineV2.getBrand());
            }

            if (findStagingLineV2.getPreInboundNo() != null && !findStagingLineV2.getPreInboundNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PRE_IB_NO", findStagingLineV2.getPreInboundNo());
            }

            if (findStagingLineV2.getRefDocNumber() != null && !findStagingLineV2.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findStagingLineV2.getRefDocNumber());
            }

            if (findStagingLineV2.getStagingNo() != null && !findStagingLineV2.getStagingNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "STG_NO", findStagingLineV2.getStagingNo());
            }

            if (findStagingLineV2.getPalletCode() != null && !findStagingLineV2.getPalletCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PAL_CODE", findStagingLineV2.getPalletCode());
            }

            if (findStagingLineV2.getCaseCode() != null && !findStagingLineV2.getCaseCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CASE_CODE", findStagingLineV2.getCaseCode());
            }

            if (findStagingLineV2.getLineNo() != null && !findStagingLineV2.getLineNo().isEmpty()) {
                List<String> lineNoString = findStagingLineV2.getLineNo().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "IB_LINE_NO", lineNoString);
            }

            if (findStagingLineV2.getItemCode() != null && !findStagingLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findStagingLineV2.getItemCode());
            }

            if (findStagingLineV2.getStatusId() != null && !findStagingLineV2.getStatusId().isEmpty()) {
                List<String> statusString = findStagingLineV2.getStatusId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "STATUS_ID", statusString);
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<StagingLineV2> encoder = Encoders.bean(StagingLineV2.class);
            Dataset<StagingLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<StagingLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Staging Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Staging Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findGrLineV2
     * @return
     * @throws Exception
     */
    public List<GrLineV2> findGrLineV2(FindGrLineV2 findGrLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "GR_NO as goodsReceiptNo, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "IB_LINE_NO as [lineNo], "
                    + "ITM_CODE as itemCode, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "ST_MTD as storageMethod, "
                    + "STATUS_ID as statusId, "
                    + "PARTNER_CODE as businessPartnerCode, "
                    + "CONT_NO as containerNo, "
                    + "INV_NO as invoiceNo, "
                    + "ITEM_TEXT as itemDescription, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "HSN_CODE as hsnCode, "
                    + "VAR_TYP as variantType, "
                    + "SPEC_ACTUAL as specificationActual, "
                    + "ITM_BARCODE as itemBarcode, "
                    + "ORD_QTY as orderQty, "
                    + "ORD_UOM as orderUom, "
                    + "GR_QTY as goodReceiptQty, "
                    + "GR_UOM as grUom, "
                    + "ACCEPT_QTY as acceptedQty, "
                    + "DAMAGE_QTY as damageQty, "
                    + "QTY_TYPE as quantityType, "
                    + "ASS_USER_ID as assignedUserId, "
                    + "PAWAY_HE_NO as putAwayHandlingEquipment, "
                    + "PA_CNF_QTY as confirmedQty, "
                    + "REM_QTY as remainingQty, "
                    + "REF_ORD_NO as referenceOrderNo, "
                    + "REF_ORD_QTY as referenceOrderQty, "
                    + "CROSS_DOCK_ALLOC_QTY as crossDockAllocationQty, "
                    + "MFR_DATE as manufacturerDate, "
                    + "EXP_DATE as expiryDate, "
                    + "STR_QTY as storageQty, "
                    + "REMARK as remark, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "GR_CTD_BY as createdBy, "
                    + "GR_CTD_ON as createdOn, "
                    + "GR_UTD_BY as updatedBy, "
                    + "GR_UTD_ON as updatedOn, "
                    + "GR_CNF_BY as confirmedBy, "
                    + "GR_CNF_ON as confirmedOn, "
                    + "INV_QTY as inventoryQuantity, "
                    + "BARCODE_ID as barcodeId, "
                    + "CBM as cbm, "
                    + "CBM_UNIT as cbmUnit, "
                    + "MFR_CODE as manufacturerCode, "
                    + "MFR_NAME as manufacturerName, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "REJ_TYPE as rejectType, "
                    + "REJ_REASON as rejectReason, "
                    + "CBM_QTY as cbmQuantity, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "ST_BIN_INTM as interimStorageBin, "
                    + "STATUS_TEXT as statusDescription, "
                    + "PURCHASE_ORDER_NUMBER as purchaseOrderNumber, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "BRANCH_CODE as branchCode, "
                    + "TRANSFER_ORDER_NO as transferOrderNo, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "IS_COMPLETED as isCompleted "
                    + "FROM tblGrline";

            List<String> conditions = new ArrayList<>();

            if (findGrLineV2.getLanguageId() != null && !findGrLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findGrLineV2.getLanguageId());
            }

            if (findGrLineV2.getCompanyCodeId() != null && !findGrLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findGrLineV2.getCompanyCodeId());
            }

            if (findGrLineV2.getPlantId() != null && !findGrLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findGrLineV2.getPlantId());
            }

            if (findGrLineV2.getWarehouseId() != null && !findGrLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findGrLineV2.getWarehouseId());
            }

            if (findGrLineV2.getManufacturerCode() != null && !findGrLineV2.getManufacturerCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_CODE", findGrLineV2.getManufacturerCode());
            }

            if (findGrLineV2.getManufacturerName() != null && !findGrLineV2.getManufacturerName().isEmpty()) {
                ConditionUtils.addCondition(conditions, "MFR_NAME", findGrLineV2.getManufacturerName());
            }

            if (findGrLineV2.getOrigin() != null && !findGrLineV2.getOrigin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ORIGIN", findGrLineV2.getOrigin());
            }

            if (findGrLineV2.getBrand() != null && !findGrLineV2.getBrand().isEmpty()) {
                ConditionUtils.addCondition(conditions, "BRAND", findGrLineV2.getBrand());
            }

            if (findGrLineV2.getPreInboundNo() != null && !findGrLineV2.getPreInboundNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PRE_IB_NO", findGrLineV2.getPreInboundNo());
            }

            if (findGrLineV2.getRefDocNumber() != null && !findGrLineV2.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findGrLineV2.getRefDocNumber());
            }

            if (findGrLineV2.getCaseCode() != null && !findGrLineV2.getCaseCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "CASE_CODE", findGrLineV2.getCaseCode());
            }

            if (findGrLineV2.getLineNo() != null && !findGrLineV2.getLineNo().isEmpty()) {
                List<String> lineNoString = findGrLineV2.getLineNo().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "IB_LINE_NO", lineNoString);
            }

            if (findGrLineV2.getItemCode() != null && !findGrLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findGrLineV2.getItemCode());
            }

            if (findGrLineV2.getStatusId() != null && !findGrLineV2.getStatusId().isEmpty()) {
                List<String> statusString = findGrLineV2.getStatusId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "STATUS_ID", statusString);
            }

            if (findGrLineV2.getInterimStorageBin() != null && !findGrLineV2.getInterimStorageBin().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ST_BIN_INTM", findGrLineV2.getInterimStorageBin());
            }

            if (findGrLineV2.getRejectType() != null && !findGrLineV2.getRejectType().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REJ_TYPE", findGrLineV2.getRejectType());
            }

            if (findGrLineV2.getRejectReason() != null && !findGrLineV2.getRejectReason().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REJ_REASON", findGrLineV2.getRejectReason());
            }

            if (findGrLineV2.getPackBarcodes() != null && !findGrLineV2.getPackBarcodes().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PACK_BARCODE", findGrLineV2.getPackBarcodes());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<GrLineV2> encoder = Encoders.bean(GrLineV2.class);
            Dataset<GrLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<GrLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find GR Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find GR Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findQualityLineV2
     * @return
     * @throws Exception
     */
    public List<QualityLineV2> findQualityLineV2(FindQualityLineV2 findQualityLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PARTNER_CODE as partnerCode, "
                    + "OB_LINE_NO as lineNumber, "
                    + "QC_NO as qualityInspectionNo, "
                    + "ITM_CODE as itemCode, "
                    + "PICK_HE_NO as actualHeNo, "
                    + "PICK_PACK_BARCODE as pickPackBarCode, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "STATUS_ID as statusId, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "ITEM_TEXT as description, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "PACK_MT_NO as packingMaterialNo, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "STR_NO as batchSerialNumber, "
                    + "QC_QTY as qualityQty, "
                    + "PICK_CNF_QTY as pickConfirmQty, "
                    + "QC_UOM as qualityConfirmUom, "
                    + "REJ_QTY as rejectQty, "
                    + "REJ_UOM as rejectUom, "
                    + "REF_FIELD_1 as referenceField1, "
                    + "REF_FIELD_2 as referenceField2, "
                    + "REF_FIELD_3 as referenceField3, "
                    + "REF_FIELD_4 as referenceField4, "
                    + "REF_FIELD_5 as referenceField5, "
                    + "REF_FIELD_6 as referenceField6, "
                    + "REF_FIELD_7 as referenceField7, "
                    + "REF_FIELD_8 as referenceField8, "
                    + "REF_FIELD_9 as referenceField9, "
                    + "REF_FIELD_10 as referenceField10, "
                    + "IS_DELETED as deletionIndicator, "
                    + "QC_CTD_BY as qualityCreatedBy, "
                    + "QC_CTD_ON as qualityCreatedOn, "
                    + "QC_CNF_BY as qualityConfirmedBy, "
                    + "QC_CNF_ON as qualityConfirmedOn, "
                    + "QC_UTD_BY as qualityUpdatedBy, "
                    + "QC_UTD_ON as qualityUpdatedOn, "
                    + "QC_REV_BY as qualityReversedBy, "
                    + "QC_REV_ON as qualityReversedOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "PARTNER_ITEM_BARCODE as barcodeId, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "MANUFACTURER_NAME as manufacturerName, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblqualityline";

            List<String> conditions = new ArrayList<>();

            if (findQualityLineV2.getLanguageId() != null && !findQualityLineV2.getLanguageId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findQualityLineV2.getLanguageId());
            }

            if (findQualityLineV2.getCompanyCodeId() != null && !findQualityLineV2.getCompanyCodeId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "C_ID", findQualityLineV2.getCompanyCodeId());
            }

            if (findQualityLineV2.getPlantId() != null && !findQualityLineV2.getPlantId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PLANT_ID", findQualityLineV2.getPlantId());
            }

            if (findQualityLineV2.getWarehouseId() != null && !findQualityLineV2.getWarehouseId().isEmpty()) {
                ConditionUtils.addCondition(conditions, "WH_ID", findQualityLineV2.getWarehouseId());
            }

            if (findQualityLineV2.getRefDocNumber() != null && !findQualityLineV2.getRefDocNumber().isEmpty()) {
                ConditionUtils.addCondition(conditions, "REF_DOC_NO", findQualityLineV2.getRefDocNumber());
            }

            if (findQualityLineV2.getPartnerCode() != null && !findQualityLineV2.getPartnerCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PARTNER_CODE", findQualityLineV2.getPartnerCode());
            }

            if (findQualityLineV2.getQualityInspectionNo() != null && !findQualityLineV2.getQualityInspectionNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "QC_NO", findQualityLineV2.getQualityInspectionNo());
            }

            if (findQualityLineV2.getStatusId() != null && !findQualityLineV2.getStatusId().isEmpty()) {
                List<String> statusString = findQualityLineV2.getStatusId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "STATUS_ID", statusString);
            }

            if (findQualityLineV2.getPreOutboundNo() != null && !findQualityLineV2.getPreOutboundNo().isEmpty()) {
                ConditionUtils.addCondition(conditions, "PRE_OB_NO", findQualityLineV2.getPreOutboundNo());
            }

            if (findQualityLineV2.getLineNumber() != null && !findQualityLineV2.getLineNumber().isEmpty()) {
                List<String> lineNumberString = findQualityLineV2.getLineNumber().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "OB_LINE_NO", lineNumberString);
            }

            if (findQualityLineV2.getItemCode() != null && !findQualityLineV2.getItemCode().isEmpty()) {
                ConditionUtils.addCondition(conditions, "ITM_CODE", findQualityLineV2.getItemCode());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<QualityLineV2> encoder = Encoders.bean(QualityLineV2.class);
            Dataset<QualityLineV2> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<QualityLineV2>> future = executor.submit(dataset::collectAsList);
            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Quality Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Quality Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchImBasicData1
     * @return
     * @throws Exception
     */
    public List<ImBasicData1V3> searchImBasicData1(SearchImBasicData1 searchImBasicData1) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "UOM_ID as uomId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "ITM_CODE as itemCode, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "TEXT as description, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "CTD_BY as createdBy, "
                    + "CTD_ON as createdOn "
                    + "FROM tblimbasicdata1";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", searchImBasicData1.getWarehouseId());

            ConditionUtils.addCondition(conditions, "ITM_CODE", searchImBasicData1.getItemCode());

            ConditionUtils.addCondition(conditions, "TEXT", searchImBasicData1.getDescription());

            if (searchImBasicData1.getItemType() != null && !searchImBasicData1.getItemType().isEmpty()) {
                List<String> itemTypeStrings = searchImBasicData1.getItemType().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "ITM_TYP_ID", itemTypeStrings);
            }

            if (searchImBasicData1.getItemGroup() != null && !searchImBasicData1.getItemGroup().isEmpty()) {
                List<String> itemGroups = searchImBasicData1.getItemGroup().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "ITM_GRP_ID", itemGroups);
            }

            if (searchImBasicData1.getSubItemGroup() != null && !searchImBasicData1.getSubItemGroup().isEmpty()) {
                List<String> subItemGroups = searchImBasicData1.getSubItemGroup().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "SUB_ITM_GRP_ID", subItemGroups);
            }

            ConditionUtils.addCondition(conditions, "C_ID", searchImBasicData1.getCompanyCodeId());

            ConditionUtils.addCondition(conditions, "MFR_PART", searchImBasicData1.getManufacturerPartNo());

            ConditionUtils.addCondition(conditions, "PLANT_ID", searchImBasicData1.getPlantId());

            ConditionUtils.addCondition(conditions, "LANG_ID", searchImBasicData1.getLanguageId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON",
                    searchImBasicData1.getStartCreatedOn(), searchImBasicData1.getEndCreatedOn());

            ConditionUtils.addDateCondition(conditions, "UTD_ON",
                    searchImBasicData1.getStartUpdatedOn(), searchImBasicData1.getEndUpdatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<ImBasicData1V3> encoder = Encoders.bean(ImBasicData1V3.class);
            Dataset<ImBasicData1V3> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<ImBasicData1V3>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Search Im Basic Data 1 Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Search Im Basic Data 1 Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param searchImBasicData1
     * @return
     * @throws Exception
     */
    public List<ImBasicData1V3> searchImBasicData1V5(SearchImBasicData1 searchImBasicData1) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "UOM_ID as uomId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "ITM_CODE as itemCode, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "TEXT as description, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "CTD_BY as createdBy, "
                    + "CTD_ON as createdOn "
                    + "FROM tblimbasicdata1";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "WH_ID", searchImBasicData1.getWarehouseId());

            ConditionUtils.addCondition(conditions, "ITM_CODE", searchImBasicData1.getItemCode());

            ConditionUtils.addCondition(conditions, "TEXT", searchImBasicData1.getDescription());

            if (searchImBasicData1.getItemType() != null && !searchImBasicData1.getItemType().isEmpty()) {
                List<String> itemTypeStrings = searchImBasicData1.getItemType().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "ITM_TYP_ID", itemTypeStrings);
            }

            if (searchImBasicData1.getItemGroup() != null && !searchImBasicData1.getItemGroup().isEmpty()) {
                List<String> itemGroups = searchImBasicData1.getItemGroup().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "ITM_GRP_ID", itemGroups);
            }

            if (searchImBasicData1.getSubItemGroup() != null && !searchImBasicData1.getSubItemGroup().isEmpty()) {
                List<String> subItemGroups = searchImBasicData1.getSubItemGroup().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "SUB_ITM_GRP_ID", subItemGroups);
            }

            ConditionUtils.addCondition(conditions, "C_ID", searchImBasicData1.getCompanyCodeId());

            ConditionUtils.addCondition(conditions, "MFR_PART", searchImBasicData1.getManufacturerPartNo());

            ConditionUtils.addCondition(conditions, "PLANT_ID", searchImBasicData1.getPlantId());

            ConditionUtils.addCondition(conditions, "LANG_ID", searchImBasicData1.getLanguageId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON",
                    searchImBasicData1.getStartCreatedOn(), searchImBasicData1.getEndCreatedOn());

            if (searchImBasicData1.getStartUpdatedOn() != null) {
                Date startUpdatedOn = searchImBasicData1.getStartUpdatedOn();
                startUpdatedOn = org.apache.commons.lang3.time.DateUtils.ceiling(startUpdatedOn, Calendar.DAY_OF_MONTH);
                conditions.add("UTD_ON >= '" + dateFormat.format(startUpdatedOn) + "'");
            }

            if (searchImBasicData1.getEndUpdatedOn() != null) {
                Date endUpdatedOn = searchImBasicData1.getEndUpdatedOn();
                endUpdatedOn = org.apache.commons.lang3.time.DateUtils.ceiling(endUpdatedOn, Calendar.DAY_OF_MONTH);
                conditions.add("UTD_ON >= '" + dateFormat.format(endUpdatedOn) + "'");
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<ImBasicData1V3> encoder = Encoders.bean(ImBasicData1V3.class);
            Dataset<ImBasicData1V3> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<ImBasicData1V3>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Search Im Basic Data 1 Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Search Im Basic Data 1 Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findInboundLineV2
     * @return
     * @throws Exception
     */
    public List<com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3> findInboundLine(FindInboundLineV2 findInboundLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT DISTINCT "
                    + "il.C_ID as companyCode, "
                    + "il.PLANT_ID as plantId, "
                    + "il.LANG_ID as languageId, "
                    + "il.WH_ID as warehouseId, "
                    + "il.REF_DOC_NO as refDocNumber, "
                    + "il.PRE_IB_NO as preInboundNo, "
                    + "il.IB_LINE_NO as lineNo, "
                    + "il.ITM_CODE as itemCode, "
                    + "il.ORD_QTY as orderQty, "
                    + "il.ORD_UOM as orderUom, "
                    + "il.ACCEPT_QTY as acceptedQty, "
                    + "il.DAMAGE_QTY as damageQty, "
                    + "il.PA_CNF_QTY as putawayConfirmedQty, "
                    + "il.VAR_QTY as varianceQty, "
                    + "il.VAR_ID as variantCode, "
                    + "il.VAR_SUB_ID as variantSubCode, "
                    + "il.IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "il.STCK_TYP_ID as stockTypeId, "
                    + "il.SP_ST_IND_ID as specialStockIndicatorId, "
                    + "il.REF_ORD_NO as referenceOrderNo, "
                    + "il.STATUS_ID as statusId, "
                    + "il.PARTNER_CODE as vendorCode, "
                    + "il.EA_DATE as expectedArrivalDate, "
                    + "il.CONT_NO as containerNo, "
                    + "il.INV_NO as invoiceNo, "
                    + "il.TEXT as description, "
                    + "il.MFR_PART as manufacturerPartNo, "
                    + "il.HSN_CODE as hsnCode, "
                    + "il.ITM_BARCODE as itemBarcode, "
                    + "il.ITM_CASE_QTY as itemCaseQty, "
                    + "il.CTD_BY as createdBy, "
                    + "il.CTD_ON as createdOn, "
                    + "il.UTD_BY as updatedBy, "
                    + "il.UTD_ON as updatedOn, "
                    + "il.IB_CNF_BY as confirmedBy, "
                    + "il.IB_CNF_ON as confirmedOn, "
                    + "il.C_TEXT as companyDescription, "
                    + "il.PLANT_TEXT as plantDescription, "
                    + "il.WH_TEXT as warehouseDescription, "
                    + "il.STATUS_TEXT as statusDescription, "
                    + "il.MFR_CODE as manufacturerCode, "
                    + "il.MFR_NAME as manufacturerName, "
                    + "il.MIDDLEWARE_ID as middlewareId, "
                    + "il.MIDDLEWARE_HEADER_ID as middlewareHeaderId, "
                    + "il.MIDDLEWARE_TABLE as middlewareTable, "
                    + "il.MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "il.REF_DOC_TYPE as referenceDocumentType, "
                    + "il.PURCHASE_ORDER_NUMBER as purchaseOrderNumber, "
                    + "il.SUPPLIER_NAME as supplierName, "
                    + "il.BRANCH_CODE as branchCode, "
                    + "il.TRANSFER_ORDER_NO as transferOrderNo, "
                    + "il.IS_COMPLETED as isCompleted, "
                    + "ih.SOURCE_BRANCH_CODE as sourceBranch "
                    + "FROM tblinboundline il "
                    + "LEFT JOIN tblinboundheader ih "
                    + "ON il.REF_DOC_NO = ih.REF_DOC_NO";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "il.C_ID", findInboundLineV2.getCompanyCodeId());

            ConditionUtils.addCondition(conditions, "il.PLANT_ID", findInboundLineV2.getPlantId());

            ConditionUtils.addCondition(conditions, "il.LANG_ID", findInboundLineV2.getLanguageId());

            ConditionUtils.addCondition(conditions, "il.WH_ID", findInboundLineV2.getWarehouseId());

            ConditionUtils.addCondition(conditions, "il.MFR_PART", findInboundLineV2.getManufacturerPartNo());

            ConditionUtils.addCondition(conditions, "il.ITM_CODE", findInboundLineV2.getItemCode());

            ConditionUtils.addCondition(conditions, "il.REF_DOC_NO", findInboundLineV2.getRefDocNumber());

            ConditionUtils.addCondition(conditions, "il.REF_FIELD_1", findInboundLineV2.getReferenceField1());

            if (findInboundLineV2.getInboundOrderTypeId() != null && !findInboundLineV2.getInboundOrderTypeId().isEmpty()) {
                List<String> headerOrderTypeStrings = findInboundLineV2.getInboundOrderTypeId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "il.IB_ORD_TYP_ID", headerOrderTypeStrings);
            }

            if (findInboundLineV2.getStatusId() != null && !findInboundLineV2.getStatusId().isEmpty()) {
                List<String> headerStatusIdStrings = findInboundLineV2.getStatusId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "il.STATUS_ID", headerStatusIdStrings);
            }

            ConditionUtils.addDateCondition(conditions, "il.IB_CNF_ON",
                    findInboundLineV2.getStartConfirmedOn(), findInboundLineV2.getEndConfirmedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE " + String.join(" AND ", conditions);
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3> encoder = Encoders.bean(com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3.class);
            Dataset<com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InboundLineV3>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Find Inbound Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Find Inbound Line Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findInventory
     * @return
     * @throws Exception
     */
    public List<InventoryV3> getInventory(FindInventoryV3 findInventory) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "INV_ID, "
                    + "LANG_ID, "
                    + "C_ID, "
                    + "PLANT_ID, "
                    + "WH_ID, "
                    + "PAL_CODE, "
                    + "CASE_CODE, "
                    + "PACK_BARCODE, "
                    + "ITM_CODE, "
                    + "VAR_ID, "
                    + "VAR_SUB_ID, "
                    + "STR_NO, "
                    + "ST_BIN, "
                    + "STCK_TYP_ID, "
                    + "SP_ST_IND_ID, "
                    + "REF_ORD_NO, "
                    + "STR_MTD, "
                    + "BIN_CL_ID, "
                    + "TEXT, "
                    + "INV_QTY, "
                    + "ALLOC_QTY, "
                    + "INV_UOM, "
                    + "MFR_DATE, "
                    + "EXP_DATE, "
                    + "IS_DELETED, "
                    + "REF_FIELD_1, "
                    + "REF_FIELD_2, "
                    + "REF_FIELD_3, "
                    + "REF_FIELD_4, "
                    + "REF_FIELD_5, "
                    + "REF_FIELD_6, "
                    + "REF_FIELD_7, "
                    + "REF_FIELD_8, "
                    + "REF_FIELD_9, "
                    + "REF_FIELD_10, "
                    + "IU_CTD_BY, "
                    + "IU_CTD_ON, "
                    + "UTD_BY, "
                    + "UTD_ON, "
                    + "MFR_CODE, "
                    + "BARCODE_ID, "
                    + "CBM, "
                    + "LEVEL_ID, "
                    + "CBM_UNIT, "
                    + "CBM_PER_QTY, "
                    + "MFR_NAME, "
                    + "ORIGIN, "
                    + "BRAND, "
                    + "REF_DOC_NO, "
                    + "C_TEXT, "
                    + "PLANT_TEXT, "
                    + "WH_TEXT, "
                    + "STCK_TYP_TEXT, "
                    + "STATUS_TEXT "
                    + "FROM tblinventory WITH (NOLOCK)";

            List<String> conditions = new ArrayList<>();

            if (findInventory.getLanguageId() != null) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findInventory.getLanguageId());
            }

            ConditionUtils.addCondition(conditions, "C_ID", findInventory.getCompanyCodeId());

            ConditionUtils.addCondition(conditions, "PLANT_ID", findInventory.getPlantId());

            ConditionUtils.addCondition(conditions, "WH_ID", findInventory.getWarehouseId());

            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findInventory.getReferenceDocumentNo());

            ConditionUtils.addCondition(conditions, "BARCODE_ID", findInventory.getBarcodeId());

            ConditionUtils.addCondition(conditions, "MFR_CODE", findInventory.getManufacturerCode());

            ConditionUtils.addCondition(conditions, "MFR_NAME", findInventory.getManufacturerName());

            ConditionUtils.addCondition(conditions, "PACK_BARCODE", findInventory.getPackBarcodes());

            ConditionUtils.addCondition(conditions, "ITM_CODE", findInventory.getItemCode());

            ConditionUtils.addCondition(conditions, "ST_BIN", findInventory.getStorageBin());

            ConditionUtils.addCondition(conditions, "TEXT", findInventory.getDescription());

            ConditionUtils.addCondition(conditions, "REF_FIELD_10", findInventory.getStorageSectionId());

            ConditionUtils.addCondition(conditions, "LEVEL_ID", findInventory.getLevelId());

            if (findInventory.getStockTypeId() != null) {
                ConditionUtils.numericConditions(conditions, "STCK_TYP_ID", findInventory.getStockTypeId());
            }

            if (findInventory.getSpecialStockIndicatorId() != null) {
                ConditionUtils.numericConditions(conditions, "SP_ST_IND_ID", findInventory.getSpecialStockIndicatorId());
            }

            if (findInventory.getBinClassId() != null) {
                ConditionUtils.numericConditions(conditions, "BIN_CL_ID", findInventory.getBinClassId());
            }

            sqlQuery += " WHERE IS_DELETED = 0 "
                    + "AND REF_FIELD_4 > 0 "
                    + "AND INV_ID IN ("
                    + "SELECT MAX(INV_ID) "
                    + "FROM tblinventory WITH (NOLOCK) "
                    + "WHERE IS_DELETED = 0 "
                    + "GROUP BY ITM_CODE, MFR_NAME, ST_BIN, PLANT_ID, WH_ID, C_ID, LANG_ID"
                    + ")";

            if (!conditions.isEmpty()) {
                sqlQuery += " AND " + String.join(" AND ", conditions);
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InventoryV3> encoder = Encoders.bean(InventoryV3.class);
            Dataset<InventoryV3> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InventoryV3>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Get Inventory Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Get Inventory Spark Exception", e);
            throw e;
        }
    }

    /**
     * Aakash Vinayak S (10-11-2026)
     * Modified spark api for hht in putaway process
     *
     * @param findInventory
     * @return
     * @throws Exception
     */
    public List<InventoryHht> getInventoryForHHt(FindInventoryV3 findInventory) throws Exception {
        try {
            String sqlQuery = "SELECT \n" +
                    "   INV_ID, inv_qty\n" +
                    "   FROM tblinventory WITH (NOLOCK)\n";

            List<String> conditions = new ArrayList<>();

            if (findInventory.getLanguageId() != null) {
                ConditionUtils.addCondition(conditions, "LANG_ID", findInventory.getLanguageId());
            }

            ConditionUtils.addCondition(conditions, "C_ID", findInventory.getCompanyCodeId());

            ConditionUtils.addCondition(conditions, "PLANT_ID", findInventory.getPlantId());

            ConditionUtils.addCondition(conditions, "WH_ID", findInventory.getWarehouseId());

            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findInventory.getReferenceDocumentNo());

            ConditionUtils.addCondition(conditions, "BARCODE_ID", findInventory.getBarcodeId());

            ConditionUtils.addCondition(conditions, "MFR_CODE", findInventory.getManufacturerCode());

            ConditionUtils.addCondition(conditions, "MFR_NAME", findInventory.getManufacturerName());

            ConditionUtils.addCondition(conditions, "PACK_BARCODE", findInventory.getPackBarcodes());

            ConditionUtils.addCondition(conditions, "ITM_CODE", findInventory.getItemCode());

            ConditionUtils.addCondition(conditions, "ST_BIN", findInventory.getStorageBin());

            ConditionUtils.addCondition(conditions, "TEXT", findInventory.getDescription());

            ConditionUtils.addCondition(conditions, "REF_FIELD_10", findInventory.getStorageSectionId());

            ConditionUtils.addCondition(conditions, "LEVEL_ID", findInventory.getLevelId());

            if (findInventory.getStockTypeId() != null) {
                ConditionUtils.numericConditions(conditions, "STCK_TYP_ID", findInventory.getStockTypeId());
            }

            if (findInventory.getSpecialStockIndicatorId() != null) {
                ConditionUtils.numericConditions(conditions, "SP_ST_IND_ID", findInventory.getSpecialStockIndicatorId());
            }

            if (findInventory.getBinClassId() != null) {
                ConditionUtils.numericConditions(conditions, "BIN_CL_ID", findInventory.getBinClassId());
            }

            sqlQuery += " WHERE IS_DELETED = 0 "
                    + "AND REF_FIELD_4 > 0 "
                    + "AND INV_ID IN ("
                    + "SELECT MAX(INV_ID) "
                    + "FROM tblinventory WITH (NOLOCK) "
                    + "WHERE IS_DELETED = 0 "
                    + "GROUP BY ITM_CODE, MFR_NAME, ST_BIN, PLANT_ID, WH_ID, C_ID, LANG_ID"
                    + ")";

            if (!conditions.isEmpty()) {
                sqlQuery += " AND " + String.join(" AND ", conditions);
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<InventoryHht> encoder = Encoders.bean(InventoryHht.class);
            Dataset<InventoryHht> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<InventoryHht>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Get Inventory For Hht Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Get Inventory For Hht Spark Exception", e);
            throw e;
        }
    }

    /**
     *
     * @param findPutAwayLineV2
     * @return
     * @throws Exception
     */
    public List<PutAwayLine> getPutAwayLine(FindPutAwayLineV2 findPutAwayLineV2) throws Exception {
        try {
            String sqlQuery = "SELECT "
                    + "C_TEXT, "
                    + "PLANT_TEXT, "
                    + "WH_TEXT, "
                    + "STATUS_TEXT, "
                    + "MFR_NAME, "
                    + "ITM_CODE, "
                    + "REF_DOC_NO, "
                    + "REF_DOC_TYPE, "
                    + "PROP_ST_BIN, "
                    + "CNF_ST_BIN, "
                    + "BARCODE_ID, "
                    + "PA_QTY, "
                    + "PA_CNF_QTY, "
                    + "PA_CNF_BY, "
                    + "PA_CTD_ON, "
                    + "PA_UTD_ON as PA_CNF_ON, "
                    + "AMS_SUP_INV "
                    + "FROM tblputawayline";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "PA_NO", findPutAwayLineV2.getPutAwayNumber());

            ConditionUtils.addCondition(conditions, "BRAND", findPutAwayLineV2.getBrand());

            ConditionUtils.addCondition(conditions, "C_ID", findPutAwayLineV2.getCompanyCodeId());

            ConditionUtils.addCondition(conditions, "PLANT_ID", findPutAwayLineV2.getPlantId());

            ConditionUtils.addCondition(conditions, "WH_ID", findPutAwayLineV2.getWarehouseId());

            ConditionUtils.addCondition(conditions, "LANG_ID", findPutAwayLineV2.getLanguageId());

            ConditionUtils.addCondition(conditions, "ITM_CODE", findPutAwayLineV2.getItemCode());

            ConditionUtils.addCondition(conditions, "ORIGIN", findPutAwayLineV2.getOrigin());

            ConditionUtils.addCondition(conditions, "BARCODE_ID", findPutAwayLineV2.getBarcodeId());

            ConditionUtils.addCondition(conditions, "CNF_ST_BIN", findPutAwayLineV2.getConfirmedStorageBin());

            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPutAwayLineV2.getRefDocNumber());

            ConditionUtils.addCondition(conditions, "GR_NO", findPutAwayLineV2.getGoodsReceiptNo());

            ConditionUtils.addCondition(conditions, "PRE_IB_NO", findPutAwayLineV2.getPreInboundNo());

            ConditionUtils.addCondition(conditions, "PROP_ST_BIN", findPutAwayLineV2.getProposedStorageBin());

            ConditionUtils.addCondition(conditions, "PACK_BARCODE", findPutAwayLineV2.getPackBarCodes());

            ConditionUtils.addCondition(conditions, "MFR_CODE", findPutAwayLineV2.getManufacturerCode());

            ConditionUtils.addCondition(conditions, "MFR_NAME", findPutAwayLineV2.getManufacturerName());

            ConditionUtils.addCondition(conditions, "PA_CNF_BY", findPutAwayLineV2.getConfirmedBy());

            ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", findPutAwayLineV2.getInboundOrderTypeId());

            ConditionUtils.numericConditions(conditions, "STATUS_ID", findPutAwayLineV2.getStatusId());

            ConditionUtils.numericConditions(conditions, "IB_LINE_NO", findPutAwayLineV2.getLineNo());

            ConditionUtils.addDateCondition(conditions, "PA_CTD_ON",
                    findPutAwayLineV2.getFromCreatedDate(), findPutAwayLineV2.getToCreatedDate());

            ConditionUtils.addDateCondition(conditions, "PA_UTD_ON",
                    findPutAwayLineV2.getFromConfirmedDate(), findPutAwayLineV2.getToConfirmedDate());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0";
            }

            Dataset<Row> data = spark.read().option("fetchSize", "10000").option("pushDownPredicate", true)
                    .jdbc(jdbcUrlAMG, "(" + sqlQuery + ") AS tmp", connPropAMG);

            Encoder<PutAwayLine> encoder = Encoders.bean(PutAwayLine.class);
            Dataset<PutAwayLine> dataset = data.as(encoder);

            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<List<PutAwayLine>> future = executor.submit(dataset::collectAsList);

            try {
                return future.get(120, TimeUnit.SECONDS);
            } catch (TimeoutException ex) {
                log.error("Get Put Away Line Spark job timeout!");
                future.cancel(true);
                throw new RuntimeException("Spark job took too long to complete", ex);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.error("Get Put Away Line Spark Exception", e);
            throw e;
        }
    }
}
