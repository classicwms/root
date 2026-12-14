package com.mnrclara.spark.core.service;

import com.mnrclara.spark.core.model.Almailem.*;
import com.mnrclara.spark.core.util.ConditionUtils;
import com.mnrclara.spark.core.util.DatabaseConnectionUtil;
import com.mnrclara.spark.core.util.SparkSessionUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.spark.sql.*;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AlmailemSparkService {

    SparkSession spark = SparkSessionUtil.createSparkSession();

    Properties connProp = DatabaseConnectionUtil.getDatabaseConnectionProperties();
    String jdbcUrl = DatabaseConnectionUtil.getJdbcUrl();

    /**
     *
     * @param findPreInboundHeaderV2
     * @return
     * @throws ParseException
     */
    public List<PreInboundHeaderV2> findPreInboundHeaderv2(FindPreInboundHeaderV2 findPreInboundHeaderV2) throws ParseException {
        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "REF_DOC_TYP as referenceDocumentType, "
                    + "STATUS_ID as statusId, "
                    + "CONT_NO as containerNo, "
                    + "NO_CONTAINERS as noOfContainers, "
                    + "CONT_TYP as containerType, "
                    + "REF_DOC_DATE as refDocDate, "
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
                    + "UTD_BY as updatedBy, "
                    + "UTD_ON as updatedOn, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName "
                    + "FROM tblpreinboundheader ";

            List<String> conditions = new ArrayList<>();
            ConditionUtils.addCondition(conditions, "LANG_ID", findPreInboundHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions, "C_ID", findPreInboundHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "PLANT_ID", findPreInboundHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions, "WH_ID", findPreInboundHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions, "PRE_IB_NO", findPreInboundHeaderV2.getPreInboundNo());
            ConditionUtils.numericConditions(conditions, "IB_ORD_TYP_ID", findPreInboundHeaderV2.getInboundOrderTypeId());
            ConditionUtils.addCondition(conditions, "REF_DOC_NO", findPreInboundHeaderV2.getRefDocNumber());

            ConditionUtils.numericConditions(conditions, "STATUS_ID", findPreInboundHeaderV2.getStatusId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON", findPreInboundHeaderV2.getStartCreatedOn(), findPreInboundHeaderV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PreInboundHeaderV2> PreInboundHeaderEncoder = Encoders.bean(PreInboundHeaderV2.class);
            Dataset<PreInboundHeaderV2> dataSetControlGroup = data.as(PreInboundHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PreInboundHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    public List<ContainerReceiptV2> findContainerReceiptV2(FindContainerReceiptV2 findContainerReceiptV2) throws ParseException{
        try {
            String sqlQuery = "SELECT " +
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
                    "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "PURCHASE_ORDER_NUMBER as purchaseOrderNumber, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable "
                    + "FROM tblcontainerreceipt ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findContainerReceiptV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findContainerReceiptV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findContainerReceiptV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findContainerReceiptV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"CONT_REC_NO",findContainerReceiptV2.getContainerReceiptNo());
            ConditionUtils.addCondition(conditions,"CONT_NO",findContainerReceiptV2.getContainerNo());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findContainerReceiptV2.getPartnerCode());
            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findContainerReceiptV2.getUnloadedBy());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",findContainerReceiptV2.getStatusId());

            ConditionUtils.addDateCondition(conditions, "CONT_REC_DATE", findContainerReceiptV2.getStartContainerReceivedDate(), findContainerReceiptV2.getEndContainerReceivedDate());
            ConditionUtils.addDateCondition(conditions, "CTD_ON", findContainerReceiptV2.getFromCreatedOn(), findContainerReceiptV2.getToCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<ContainerReceiptV2> containerReceiptEncoder = Encoders.bean(ContainerReceiptV2.class);
            Dataset<ContainerReceiptV2> dataSetControlGroup = data.as(containerReceiptEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find ContainerReceipt Spark Exception : " + e.toString());
            throw e;
        }
    }


    public List<GrHeaderV2> findGrHeaderV2(SearchGrHeaderV2 searchGrHeaderV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "STG_NO as stagingNo, "
                    + "GR_NO as goodsReceiptNo, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "STATUS_ID as statusId, "
                    + "GR_MTD as grMethod, "
                    + "CONT_REC_NO as containerReceiptNo, "
                    + "DOCK_ALL_NO as dockAllocationNo, "
                    + "CONT_NO as containerNo, "
                    + "VEH_NO as vehicleNo, "
                    + "EA_DATE as expectedArrivalDate, "
                    + "GR_DATE as goodsReceiptDate, "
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
                    + "GR_CTD_BY as createdBy, "
                    + "GR_CTD_ON as createdOn, "
                    + "GR_UTD_BY as updatedBy, "
                    + "GR_UTD_ON as updatedOn, "
                    + "GR_CNF_BY as confirmedBy, "
                    + "GR_CNF_ON as confirmedOn, "
                    + "ACCEPT_QTY as acceptedQuantity, "
                    + "DAMAGE_QTY as damagedQuantity, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "REF_DOC_TYPE as referenceDocumentType "
                    + "FROM tblgrheader ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.numericConditions(conditions,"IB_ORD_TYP_ID",searchGrHeaderV2.getInboundOrderTypeId());

            ConditionUtils.addCondition(conditions,"GR_NO",searchGrHeaderV2.getGoodsReceiptNo());
            ConditionUtils.addCondition(conditions,"PRE_IB_NO",searchGrHeaderV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",searchGrHeaderV2.getRefDocNumber());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchGrHeaderV2.getStatusId());

            ConditionUtils.addCondition(conditions,"WH_ID",searchGrHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"LANG_ID",searchGrHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",searchGrHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchGrHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions,"CASE_CODE",searchGrHeaderV2.getCaseCode());
            ConditionUtils.addCondition(conditions,"GR_CTD_BY",searchGrHeaderV2.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "GR_CTD_ON", searchGrHeaderV2.getStartCreatedOn(), searchGrHeaderV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<GrHeaderV2> GrHeaderEncoderV2 = Encoders.bean(GrHeaderV2.class);
            Dataset<GrHeaderV2> dataSetControlGroup = data.as(GrHeaderEncoderV2);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find GrHeader Spark Exception : " + e.toString());
            throw e;
        }
    }


    public List<PutAwayHeaderV2> findPutAwayHeaderV2(SearchPutAwayHeaderV2 searchPutAwayHeaderV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "GR_NO as goodsReceiptNo, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "PAL_CODE as palletCode, "
                    + "CASE_CODE as caseCode, "
                    + "PACK_BARCODE as packBarcodes, "
                    + "PA_NO as putAwayNumber, "
                    + "PROP_ST_BIN as proposedStorageBin, "
                    + "PA_QTY as putAwayQuantity, "
                    + "PA_UOM as putAwayUom, "
                    + "STR_TYP_ID as strategyTypeId, "
                    + "ST_NO as strategyNo, "
                    + "PROP_HE_NO as proposedHandlingEquipment, "
                    + "ASS_USER_ID as assignedUserId, "
                    + "STATUS_ID as statusId, "
                    + "QTY_TYPE as quantityType, "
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
                    + "PA_CTD_BY as createdBy, "
                    + "PA_CTD_ON as createdOn, "
                    + "PA_UTD_BY as updatedBy, "
                    + "PA_UTD_ON as updatedOn, "
                    + "PA_CNF_BY as confirmedBy, "
                    + "PA_CNF_ON as confirmedOn, "
                    + "INV_QTY as inventoryQuantity, "
                    + "BARCODE_ID as barcodeId, "
                    + "MFR_DATE as manufacturerDate, "
                    + "EXP_DATE as expiryDate, "
                    + "MFR_CODE as manufacturerCode, "
                    + "MFR_NAME as manufacturerName, "
                    + "ORIGIN as origin, "
                    + "BRAND as brand, "
                    + "ORD_QTY as orderQty, "
                    + "CBM as cbm, "
                    + "CBM_UNIT as cbmUnit, "
                    + "CBM_QTY as cbmQuantity, "
                    + "APP_STATUS as approvalStatus, "
                    + "REMARK as remark, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "ACTUAL_PACK_BARCODE as actualPackBarcodes, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "TRANSFER_ORDER_DATE as transferOrderDate, "
                    + "IS_COMPLETED as isCompleted, "
                    + "IS_CANCELLED as isCancelled, "
                    + "M_UPDATED_ON as mUpdatedOn, "
                    + "SOURCE_BRANCH_CODE as sourceBranchCode, "
                    + "SOURCE_COMPANY_CODE as sourceCompanyCode, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "LEVEL_ID as levelId "
                    + "FROM tblputawayheader ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",searchPutAwayHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",searchPutAwayHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",searchPutAwayHeaderV2.getPackBarcodes());
            ConditionUtils.addCondition(conditions,"PA_NO",searchPutAwayHeaderV2.getPutAwayNumber());
            ConditionUtils.addCondition(conditions,"PROP_ST_BIN",searchPutAwayHeaderV2.getProposedStorageBin());
            ConditionUtils.addCondition(conditions,"MFR_CODE",searchPutAwayHeaderV2.getManufacturerCode());
            ConditionUtils.addCondition(conditions,"MFR_NAME",searchPutAwayHeaderV2.getManufacturerName());
            ConditionUtils.addCondition(conditions,"ORIGIN",searchPutAwayHeaderV2.getOrigin());
            ConditionUtils.addCondition(conditions,"BRAND",searchPutAwayHeaderV2.getBrand());
            ConditionUtils.addCondition(conditions,"PROP_HE_NO",searchPutAwayHeaderV2.getProposedHandlingEquipment());
            ConditionUtils.addCondition(conditions,"BARCODE_ID",searchPutAwayHeaderV2.getBarcodeId());
            ConditionUtils.addCondition(conditions,"C_ID",searchPutAwayHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchPutAwayHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions,"LANG_ID",searchPutAwayHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"PA_CTD_BY",searchPutAwayHeaderV2.getCreatedBy());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchPutAwayHeaderV2.getStatusId());

            ConditionUtils.addDateCondition(conditions, "PA_CTD_ON", searchPutAwayHeaderV2.getStartCreatedOn(), searchPutAwayHeaderV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);


            Encoder<PutAwayHeaderV2> putAwayHeaderEncoderV2 = Encoders.bean(PutAwayHeaderV2.class);
            Dataset<PutAwayHeaderV2> dataSetControlGroup = data.as(putAwayHeaderEncoderV2);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PutAwayHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findStagingHeaderV2
     * @return
     * @throws ParseException
     */
    public List<StagingHeaderV2> findStagingHeader(FindStagingHeaderV2 findStagingHeaderV2) throws ParseException {


        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCode, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_IB_NO as preInboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "STG_NO as stagingNo, "
                    + "IB_ORD_TYP_ID as inboundOrderTypeId, "
                    + "STATUS_ID as statusId, "
                    + "CONT_REC_NO as containerReceiptNo, "
                    + "DOCK_ALL_NO as dockAllocationNo, "
                    + "CONT_NO as containerNo, "
                    + "VEH_NO as vechicleNo, "
                    + "GR_MTD as grMtd, "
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
                    + "ST_CTD_BY as createdBy, "
                    + "ST_CTD_ON as createdOn, "
                    + "ST_UTD_BY as updatedBy, "
                    + "ST_UTD_ON as updatedOn, "
                    + "ST_CNF_BY as confirmedBy, "
                    + "ST_CNF_ON as confirmedOn, "

                    //v2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "AMS_SUP_INV as AMSSupplierInvoiceNo, "
                    + "REF_DOC_TYPE as referenceDocumentType "
                    + "FROM tblstagingheader ";

            List<String> conditions = new ArrayList<>();

            if(findStagingHeaderV2.getInboundOrderTypeId() != null && !findStagingHeaderV2.getInboundOrderTypeId().isEmpty()) {
                List<String> inboundOrderTypeString = findStagingHeaderV2.getInboundOrderTypeId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions,"IB_ORD_TYP_ID",inboundOrderTypeString);
            }
            ConditionUtils.addCondition(conditions,"STG_NO",findStagingHeaderV2.getStagingNo());
            ConditionUtils.addCondition(conditions,"PRE_IB_NO",findStagingHeaderV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findStagingHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"WH_ID",findStagingHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"ST_CTD_BY",findStagingHeaderV2.getCreatedBy());
            ConditionUtils.addCondition(conditions,"C_ID",findStagingHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findStagingHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions,"LANG_ID",findStagingHeaderV2.getLanguageId());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",findStagingHeaderV2.getStatusId());

            ConditionUtils.addDateCondition(conditions, "ST_CTD_ON", findStagingHeaderV2.getStartCreatedOn(), findStagingHeaderV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<StagingHeaderV2> stagingHeaderEncoder = Encoders.bean(StagingHeaderV2.class);
            Dataset<StagingHeaderV2> dataSetControlGroup = data.as(stagingHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find StagingHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findInboundHeader
     * @return
     * @throws ParseException
     */
    public List<InboundHeaderV4> findInboundHeader(FindInboundHeaderV2 findInboundHeader) throws ParseException {

        try {
            String sqlQuery = "SELECT " +
                    "h.LANG_ID as languageId, " +
                    "h.C_ID as companyCode, " +
                    "h.PLANT_ID as plantId, " +
                    "h.WH_ID as warehouseId, " +
                    "h.REF_DOC_NO as refDocNumber, " +
                    "h.PRE_IB_NO as preInboundNo, " +
                    "h.STATUS_ID as statusId, " +
                    "h.IB_ORD_TYP_ID as inboundOrderTypeId, " +
                    "h.CONT_NO as containerNo, " +
                    "h.VEH_NO as vechicleNo, " +
                    "h.IB_TEXT as headerText, " +
                    "h.IS_DELETED as deletionIndicator, " +
                    "h.REF_FIELD_1 as referenceField1, " +
                    "h.REF_FIELD_2 as referenceField2, " +
                    "h.REF_FIELD_3 as referenceField3, " +
                    "h.REF_FIELD_4 as referenceField4, " +
                    "h.REF_FIELD_5 as referenceField5, " +
                    "h.REF_FIELD_6 as referenceField6, " +
                    "h.REF_FIELD_7 as referenceField7, " +
                    "h.REF_FIELD_8 as referenceField8, " +
                    "h.REF_FIELD_9 as referenceField9, " +
                    "h.REF_FIELD_10 as referenceField10, " +
                    "h.CTD_BY as createdBy, " +
                    "h.CTD_ON as createdOn, " +
                    "h.UTD_BY as updatedBy, " +
                    "h.UTD_ON as updatedOn, " +
                    "h.IB_CNF_BY as confirmedBy, " +
                    "h.IB_CNF_ON as confirmedOn, " +
                    "h.C_TEXT as companyDescription, " +
                    "h.PLANT_TEXT as plantDescription, " +
                    "h.WH_TEXT as warehouseDescription, " +
                    "h.STATUS_TEXT as statusDescription, " +
                    "h.PURCHASE_ORDER_NUMBER as purchaseOrderNumber, " +
                    "h.MIDDLEWARE_ID as middlewareId, " +
                    "h.MIDDLEWARE_TABLE as middlewareTable, " +
                    "h.MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                    "h.REF_DOC_TYPE as referenceDocumentType, " +
                    "h.CSTR_COD as customerCode, " +
                    "h.TFR_REQ_TYP as TransferRequestType, " +
                    "h.AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                    "h.count_of_ord_lines as countOfOrderLines, " +
                    "h.received_lines as receivedLines " +
                    "FROM tblinboundheader h " ;


            List<String> conditions = new ArrayList<>();
            ConditionUtils.addCondition(conditions, "h.WH_ID", findInboundHeader.getWarehouseId());
            ConditionUtils.addCondition(conditions, "h.CONT_NO", findInboundHeader.getContainerNo());
            ConditionUtils.addCondition(conditions, "h.C_ID", findInboundHeader.getCompanyCodeId());
            ConditionUtils.addCondition(conditions, "h.PLANT_ID", findInboundHeader.getPlantId());
            ConditionUtils.addCondition(conditions, "h.LANG_ID", findInboundHeader.getLanguageId());
            ConditionUtils.addCondition(conditions, "h.REF_DOC_NO", findInboundHeader.getRefDocNumber());

            ConditionUtils.numericConditions(conditions, "h.STATUS_ID", findInboundHeader.getStatusId());
            ConditionUtils.numericConditions(conditions, "h.IB_ORD_TYP_ID", findInboundHeader.getInboundOrderTypeId());
            ConditionUtils.addDateCondition(conditions, "h.CTD_ON", findInboundHeader.getStartCreatedOn(), findInboundHeader.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "h.IB_CNF_ON", findInboundHeader.getStartConfirmedOn(), findInboundHeader.getEndConfirmedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE h.IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE h.IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);


            Encoder<InboundHeaderV4> putAwayLineEncoder = Encoders.bean(InboundHeaderV4.class);
            Dataset<InboundHeaderV4> dataset = data.as(putAwayLineEncoder);
            return dataset.collectAsList();

        } catch (Exception e) {
            log.error("Find InboundHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findPreObHeader
     * @return
     * @throws ParseException
     */
    public List<PreOutboundHeaderV2> findPreOutboundHeader(FindPreOutboundHeaderV2 findPreObHeader) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "PARTNER_CODE as partnerCode, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "REF_DOC_TYP as referenceDocumentType, "
                    + "STATUS_ID as statusId, "
                    + "REF_DOC_DATE as refDocDate, "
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
                    + "REMARK as remarks, "
                    + "PRE_OB_CTD_BY as createdBy, "
                    + "PRE_OB_CTD_ON as createdOn, "
                    + "PRE_OB_UTD_BY as updatedBy, "
                    + "PRE_OB_UTD_ON as updatedOn, "

                    //v2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "FROM_BRANCH_CODE as fromBranchCode, "
                    + "IS_COMPLETED as isCompleted, "
                    + "IS_CANCELLED as isCancelled, "
                    + "M_UPDATED_ON as mUpdatedOn, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblpreoutboundheader ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findPreObHeader.getWarehouseId());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findPreObHeader.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PRE_OB_NO",findPreObHeader.getPreOutboundNo());
            ConditionUtils.numericConditions(conditions,"OB_ORD_TYP_ID",findPreObHeader.getOutboundOrderTypeId());
            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findPreObHeader.getSoType());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findPreObHeader.getSoNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findPreObHeader.getPartnerCode());
            ConditionUtils.numericConditions(conditions,"STATUS_ID", findPreObHeader.getStatusId());
            ConditionUtils.addCondition(conditions,"PRE_OB_CTD_BY",findPreObHeader.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "REQ_DEL_DATE", findPreObHeader.getStartRequiredDeliveryDate(), findPreObHeader.getEndRequiredDeliveryDate());
            ConditionUtils.addDateCondition(conditions, "REF_DOC_DATE", findPreObHeader.getStartOrderDate(), findPreObHeader.getEndOrderDate());
            ConditionUtils.addDateCondition(conditions, "PRE_OB_CTD_ON", findPreObHeader.getStartCreatedOn(), findPreObHeader.getEndCreatedOn());

            ConditionUtils.addCondition(conditions,"C_ID",findPreObHeader.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"LANG_ID",findPreObHeader.getLanguageId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findPreObHeader.getPlantId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PreOutboundHeaderV2> preOutboundHeaderEncoder = Encoders.bean(PreOutboundHeaderV2.class);
            Dataset<PreOutboundHeaderV2> dataSetControlGroup = data.as(preOutboundHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PreOutboundHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findOrderManagementLine
     * @return
     * @throws ParseException
     */
    public List<OrderManagementLineV2> findOrderManagementLine(FindOrderManagementLineV2 findOrderManagementLine)
            throws ParseException {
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
                    + "ITM_CODE as itemCode, "
                    + "PROP_ST_BIN as proposedStorageBin, "
                    + "PROP_PACK_BARCODE as proposedPackBarCode, "
                    + "PU_NO as pickupNumber, "
                    + "VAR_ID as variantCode, "
                    + "VAR_SUB_ID as variantSubCode, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "STATUS_ID as statusId, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "ITEM_TEXT as description, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "HSN_CODE as hsnCode, "
                    + "ITM_BARCODE as itemBarcode, "
                    + "ORD_QTY as orderQty, "
                    + "ORD_UOM as orderUom, "
                    + "INV_QTY as inventoryQty, "
                    + "ALLOC_QTY as allocatedQty, "
                    + "RE_ALLOC_QTY as reAllocatedQty, "
                    + "STR_TYP_ID as strategyTypeId, "
                    + "ST_NO as strategyNo, "
                    + "REQ_DEL_DATE as requiredDeliveryDate, "
                    + "PROP_STR_NO as proposedBatchSerialNumber, "
                    + "PROP_PAL_CODE as proposedPalletCode, "
                    + "PROP_CASE_CODE as proposedCaseCode, "
                    + "PROP_HE_NO as proposedHeNo, "
                    + "PROP_PICKER_ID as proposedPicker, "
                    + "ASS_PICKER_ID as assignedPickerId, "
                    + "REASS_PICKER_ID as reassignedPickerId, "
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
                    + "RE_ALLOC_BY as reAllocatedBy, "
                    + "RE_ALLOC_ON as reAllocatedOn, "
                    + "PICK_UP_CTD_BY as pickupCreatedBy, "
                    + "PICK_UP_CTD_ON as pickupCreatedOn, "
                    + "PICK_UP_UTD_BY as pickupUpdatedBy, "
                    + "PICK_UP_UTD_ON as pickupUpdatedOn, "
                    + "PICKER_ASSIGN_BY as pickerAssignedBy, "
                    + "PICKER_ASSIGN_ON as pickerAssignedOn, "
                    + "PICKER_REASSIGN_BY as pickerReassignedBy, "
                    + "PICKER_REASSIGN_ON as pickerReassignedOn, "

                    //v2 fields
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
                    + "MANUFACTURER_FULL_NAME as manufacturerFullName, "
                    + "TRANSFER_ORDER_NO as transferOrderNo, "
                    + "RET_ORDER_NO as returnOrderNo, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "IS_COMPLETED as isCompleted, "
                    + "IS_CANCELLED as isCancelled, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblordermangementline ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findOrderManagementLine.getWarehouseId());
            ConditionUtils.addCondition(conditions,"PRE_OB_NO",findOrderManagementLine.getPreOutboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findOrderManagementLine.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findOrderManagementLine.getPartnerCode());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findOrderManagementLine.getItemCode());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findOrderManagementLine.getStatusId());
            ConditionUtils.numericConditions(conditions,"OB_ORD_TYP_ID", findOrderManagementLine.getOutboundOrderTypeId());

            ConditionUtils.addCondition(conditions,"ITEM_TEXT",findOrderManagementLine.getDescription());
            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findOrderManagementLine.getSoType());

            ConditionUtils.addDateCondition(conditions, "REQ_DEL_DATE", findOrderManagementLine.getStartRequiredDeliveryDate(), findOrderManagementLine.getEndRequiredDeliveryDate());

            ConditionUtils.addCondition(conditions,"LANG_ID",findOrderManagementLine.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findOrderManagementLine.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findOrderManagementLine.getPlantId());
            ConditionUtils.addCondition(conditions,"MFR_NAME",findOrderManagementLine.getManufacturerName());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<OrderManagementLineV2> OrderManagementLineEncoder = Encoders.bean(OrderManagementLineV2.class);
            Dataset<OrderManagementLineV2> dataSetControlGroup = data.as(OrderManagementLineEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find OrderManagementLine Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findPickupHeaderV2
     * @return
     * @throws ParseException
     */
    public List<PickupHeaderV2> findPickupHeaderV2(FindPickupHeaderV2 findPickupHeaderV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PARTNER_CODE as partnerCode, "
                    + "PU_NO as pickupNumber, "
                    + "OB_LINE_NO as lineNumber, "
                    + "ITM_CODE as itemCode, "
                    + "PROP_ST_BIN as proposedStorageBin, "
                    + "PROP_PACK_BARCODE as proposedPackBarCode, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "PICK_TO_QTY as pickToQty, "
                    + "PICK_UOM as pickUom, "
                    + "STCK_TYP_ID as stockTypeId, "
                    + "SP_ST_IND_ID as specialStockIndicatorId, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "STATUS_ID as statusId, "
                    + "ASS_PICKER_ID as assignedPickerId, "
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
                    + "PICK_CTD_BY as pickupCreatedBy, "
                    + "PICK_CTD_ON as pickupCreatedOn, "
                    + "PICK_CNF_BY as pickConfimedBy, "
                    + "PICK_CNF_ON as pickConfimedOn, "
                    + "PICK_UTD_BY as pickUpdatedBy, "
                    + "PICK_UTD_ON as pickUpdatedOn, "
                    + "PICK_REV_BY as pickupReversedBy, "
                    + "PICK_REV_ON as pickupReversedOn, "

                    // V2 fields
                    + "INV_QTY as inventoryQuantity, "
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
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "FROM_BRANCH_CODE as fromBranchCode, "
                    + "IS_COMPLETED as isCompleted, "
                    + "IS_CANCELLED as isCancelled, "
                    + "M_UPDATED_ON as mUpdatedOn, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "CUSTOMER_NAME as customerName, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblpickupheader  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findPickupHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findPickupHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findPickupHeaderV2.getPartnerCode());
            ConditionUtils.addCondition(conditions,"PU_NO",findPickupHeaderV2.getPickupNumber());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findPickupHeaderV2.getItemCode());
            ConditionUtils.addCondition(conditions,"PROP_ST_BIN",findPickupHeaderV2.getProposedStorageBin());
            ConditionUtils.addCondition(conditions,"PROP_PACK_BARCODE",findPickupHeaderV2.getProposedPackCode());

            ConditionUtils.numericConditions(conditions,"OB_ORD_TYP_ID",findPickupHeaderV2.getOutboundOrderTypeId());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findPickupHeaderV2.getStatusId());

            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findPickupHeaderV2.getSoType());
            ConditionUtils.addCondition(conditions,"ASS_PICKER_ID",findPickupHeaderV2.getAssignedPickerId());
            ConditionUtils.addCondition(conditions,"LEVEL_ID",findPickupHeaderV2.getLevelId());

            ConditionUtils.addCondition(conditions,"LANG_ID",findPickupHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findPickupHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findPickupHeaderV2.getPlantId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PickupHeaderV2> pickupHeaderEncoder = Encoders.bean(PickupHeaderV2.class);
            Dataset<PickupHeaderV2> dataSetControlGroup = data.as(pickupHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PickupHeader Spark Exception : " + e.toString());
            throw e;
        }

    }

    /**
     *
     * @param findQualityHeaderV2
     * @return
     * @throws ParseException
     */
    public List<QualityHeaderV2> findQualityHeaderV2(FindQualityHeaderV2 findQualityHeaderV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PARTNER_CODE as partnerCode, "
                    + "PU_NO as pickupNumber, "
                    + "QC_NO as qualityInspectionNo, "
                    + "PICK_HE_NO as actualHeNo, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "STATUS_ID as statusId, "
                    + "QC_TO_QTY as qcToQty, "
                    + "QC_UOM as qcUom, "
                    + "MFR_PART as manufacturerPartNo, "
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
                    + "QC_CTD_BY as qualityCreatedBy, "
                    + "QC_CTD_ON as qualityCreatedOn, "
                    + "QC_CNF_BY as qualityConfirmedBy, "
                    + "QC_CNF_ON as qualityConfirmedOn, "
                    + "QC_UTD_BY as qualityUpdatedBy, "
                    + "QC_UTD_ON as qualityUpdatedOn, "
                    + "QC_REV_BY as qualityReversedBy, "
                    + "QC_REV_ON as qualityReversedOn, "

                    // V2 fields
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "REF_DOC_TYPE as referenceDocumentType, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "MFR_NAME as manufacturerName, "
                    + "TARGET_BRANCH_CODE as targetBranchCode, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tblqualityheader  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findQualityHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findQualityHeaderV2.getPartnerCode());
            ConditionUtils.addCondition(conditions,"QC_NO",findQualityHeaderV2.getQualityInspectionNo());
            ConditionUtils.addCondition(conditions,"PICK_HE_NO",findQualityHeaderV2.getActualHeNo());

            ConditionUtils.numericConditions(conditions,"OB_ORD_TYP_ID",findQualityHeaderV2.getOutboundOrderTypeId());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findQualityHeaderV2.getStatusId());

            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findQualityHeaderV2.getSoType());
            ConditionUtils.addCondition(conditions,"WH_ID",findQualityHeaderV2.getWarehouseId());

            ConditionUtils.addDateCondition(conditions, "QC_CTD_ON", findQualityHeaderV2.getStartQualityCreatedOn(), findQualityHeaderV2.getEndQualityCreatedOn());

            ConditionUtils.addCondition(conditions,"LANG_ID",findQualityHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findQualityHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findQualityHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions,"PRE_OB_NO",findQualityHeaderV2.getPreOutboundNo());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<QualityHeaderV2> qualityHeaderEncoder = Encoders.bean(QualityHeaderV2.class);
            Dataset<QualityHeaderV2> dataSetControlGroup = data.as(qualityHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find QualityHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findOutBoundHeaderV2
     * @return
     * @throws ParseException
     */
    public List<OutBoundHeaderV2> findOutBoundHeaderV2(FindOutBoundHeaderV2 findOutBoundHeaderV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "PRE_OB_NO as preOutboundNo, "
                    + "REF_DOC_NO as refDocNumber, "
                    + "PARTNER_CODE as partnerCode, "
                    + "DLV_ORD_NO as deliveryOrderNo, "
                    + "REF_DOC_TYP as referenceDocumentType, "
                    + "OB_ORD_TYP_ID as outboundOrderTypeId, "
                    + "STATUS_ID as statusId, "
                    + "REF_DOC_DATE as refDocDate, "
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
                    + "REMARK as remarks, "
                    + "DLV_CTD_BY as createdBy, "
                    + "DLV_CTD_ON as createdOn, "
                    + "DLV_CNF_BY as deliveryConfirmedBy, "
                    + "DLV_CNF_ON as deliveryConfirmedOn, "
                    + "DLV_UTD_BY as updatedBy, "
                    + "DLV_UTD_ON as updatedOn, "
                    + "DLV_REV_BY as reversedBy, "
                    + "DLV_REV_ON as reversedOn, "

                    // V2 fields
                    + "INVOICE_NO as invoiceNumber, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "STATUS_TEXT as statusDescription, "
                    + "MIDDLEWARE_ID as middlewareId, "
                    + "MIDDLEWARE_TABLE as middlewareTable, "
                    + "SALES_ORDER_NUMBER as salesOrderNumber, "
                    + "SALES_INVOICE_NUMBER as salesInvoiceNumber, "
                    + "PICK_LIST_NUMBER as pickListNumber, "
                    + "INVOICE_DATE as invoiceDate, "
                    + "DELIVERY_TYPE as deliveryType, "
                    + "CUSTOMER_ID as customerId, "
                    + "CUSTOMER_NAME as customerName, "
                    + "ADDRESS as address, "
                    + "PHONE_NUMBER as phoneNumber, "
                    + "ALTERNATE_NO as alternateNo, "
                    + "STATUS as status, "
                    + "SUPPLIER_INVOICE_NO as supplierInvoiceNo, "
                    + "TOKEN_NUMBER as tokenNumber, "
                    + "FROM_BRANCH_CODE as fromBranchCode, "
                    + "IS_COMPLETED as isCompleted, "
                    + "IS_CANCELLED as isCancelled, "
                    + "M_UPDATED_ON as mUpdatedOn, "
                    + "PICK_LINE_COUNT as countOfPickedLine, "
                    + "SUM_PICK_QTY as sumOfPickedQty, "
                    + "CSTR_COD as customerCode, "
                    + "TFR_REQ_TYP as TransferRequestType, "
                    + "IMS_SALE_TYP_CODE as imsSaleTypeCode "
                    + "FROM tbloutboundheader ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findOutBoundHeaderV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findOutBoundHeaderV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findOutBoundHeaderV2.getPartnerCode());
            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findOutBoundHeaderV2.getSoType());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",findOutBoundHeaderV2.getStatusId());
            ConditionUtils.numericConditions(conditions,"OB_ORD_TYP_ID",findOutBoundHeaderV2.getOutboundOrderTypeId());

            ConditionUtils.addDateCondition(conditions, "REQ_DEL_DATE", findOutBoundHeaderV2.getStartRequiredDeliveryDate(), findOutBoundHeaderV2.getEndRequiredDeliveryDate());
            ConditionUtils.addDateCondition(conditions, "DLV_CNF_ON", findOutBoundHeaderV2.getStartDeliveryConfirmedOn(), findOutBoundHeaderV2.getEndDeliveryConfirmedOn());

            ConditionUtils.addCondition(conditions,"LANG_ID",findOutBoundHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findOutBoundHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findOutBoundHeaderV2.getPlantId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<OutBoundHeaderV2> outBoundHeaderEncoder = Encoders.bean(OutBoundHeaderV2.class);
            Dataset<OutBoundHeaderV2> dataSetControlGroup = data.as(outBoundHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find ContainerReceipt Spark Exception : " + e.toString());
            throw e;
        }

    }

    /**
     * @param findOutBoundReversal
     * @return
     * @throws ParseException
     */
    public List<OutBoundReversalV2> findOutBoundReversal(FindOutBoundReversalV2 findOutBoundReversal) throws ParseException {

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
                    + "ITM_CODE as itemCode,"
                    + "PACK_BARCODE as packBarcode," +
                    " REV_QTY as reversedQty," +
                    "STATUS_ID as statusId," +
                    "REF_FIELD_1 as referenceField1," +
                    "REF_FIELD_2 as referenceField2," +
                    "REF_FIELD_3 as referenceField3," +
                    "REF_FIELD_4 as referenceField4," +
                    "REF_FIELD_5 as referenceField5," +
                    "REF_FIELD_6 as referenceField6," +
                    "REF_FIELD_7 as referenceField7," +
                    "REF_FIELD_8 as referenceField8," +
                    "REF_FIELD_9 as referenceField9," +
                    "REF_FIELD_10 as referenceField10," +
                    "IS_DELETED as deletionIndicator," +
                    "OB_REV_BY as reversedBy," +
                    "OB_REV_ON as reversedOn, " +
                    //v2 fields
                    "C_TEXT as companyDescription, " +
                    "PLANT_TEXT as plantDescription, " +
                    "WH_TEXT as warehouseDescription, " +
                    "STATUS_TEXT as statusDescription, " +
                    "MIDDLEWARE_ID as middlewareId, " +
                    "MIDDLEWARE_TABLE as middlewareTable, " +
                    "REF_DOC_TYPE as referenceDocumentType, " +
                    "SALES_ORDER_NUMBER as salesOrderNumber, " +
                    "TARGET_BRANCH_CODE as targetBranchCode, " +
                    "SALES_INVOICE_NUMBER as salesInvoiceNumber," +
                    "SUPPLIER_INVOICE_NO as supplierInvoiceNo, " +
                    "PICK_LIST_NUMBER as pickListNumber, " +
                    "TOKEN_NUMBER as tokenNumber, " +
                    "MFR_NAME as manufacturerName, " +
                    "CSTR_COD as customerCode, " +
                    "TFR_REQ_TYP as TransferRequestType, " +
                    "PARTNER_ITEM_BARCODE as barcodeId " +
                    " FROM tbloutboundreversal  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"OB_REVERSAL_NO",findOutBoundReversal.getOutboundReversalNo());
            ConditionUtils.addCondition(conditions,"REVERSAL_TYPE",findOutBoundReversal.getReversalType());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findOutBoundReversal.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findOutBoundReversal.getPartnerCode());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findOutBoundReversal.getItemCode());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",findOutBoundReversal.getPackBarcode());
            ConditionUtils.addCondition(conditions,"OB_REV_BY",findOutBoundReversal.getReversedBy());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",findOutBoundReversal.getStatusId());

            ConditionUtils.addDateCondition(conditions, "OB_REV_ON", findOutBoundReversal.getStartReversedOn(), findOutBoundReversal.getEndReversedOn());

            ConditionUtils.addCondition(conditions,"LANG_ID",findOutBoundReversal.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findOutBoundReversal.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findOutBoundReversal.getPlantId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<OutBoundReversalV2> outBoundReversalEncoder = Encoders.bean(OutBoundReversalV2.class);
            Dataset<OutBoundReversalV2> dataSetControlGroup = data.as(outBoundReversalEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find OutBoundReversal Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param searchStorageBin
     * @return
     * @throws ParseException
     */
    public List<StorageBin> findStorageBin(SearchStorageBin searchStorageBin) throws ParseException {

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
                    + "FROM tblstoragebin ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"AISLE_ID",searchStorageBin.getAisleNumber());
            ConditionUtils.addCondition(conditions,"ST_BIN",searchStorageBin.getStorageBin());
            ConditionUtils.addCondition(conditions,"WH_ID",searchStorageBin.getWarehouseId());
            ConditionUtils.numericConditions(conditions,"FL_ID",searchStorageBin.getFloorId());
            ConditionUtils.addCondition(conditions,"ST_SEC_ID",searchStorageBin.getStorageSectionId());
            ConditionUtils.addCondition(conditions,"ROW_ID",searchStorageBin.getRowId());
            ConditionUtils.addCondition(conditions,"LANG_ID",searchStorageBin.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",searchStorageBin.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchStorageBin.getPlantId());
            ConditionUtils.addCondition(conditions,"SPAN_ID",searchStorageBin.getSpanId());
            ConditionUtils.addCondition(conditions,"SHELF_ID",searchStorageBin.getShelfId());

            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchStorageBin.getStatusId());
            ConditionUtils.addCondition(conditions,"CTD_BY",searchStorageBin.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "CTD_ON", searchStorageBin.getStartCreatedOn(), searchStorageBin.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "UTD_ON", searchStorageBin.getStartUpdatedOn(), searchStorageBin.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<StorageBin> stagingHeaderEncoder = Encoders.bean(StorageBin.class);
            Dataset<StorageBin> dataSetControlGroup = data.as(stagingHeaderEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find StorageBin Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param searchPickupLine
     * @return
     * @throws ParseException
     */
    public List<PickupLine> findPickupLines(SearchPickupLineV2 searchPickupLine) throws ParseException {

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
                    + "FROM tblpickupline ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",searchPickupLine.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",searchPickupLine.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchPickupLine.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",searchPickupLine.getWarehouseId());
            ConditionUtils.addCondition(conditions,"PRE_OB_NO",searchPickupLine.getPreOutboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",searchPickupLine.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",searchPickupLine.getPartnerCode());

            ConditionUtils.numericConditions(conditions,"OB_LINE_NO",searchPickupLine.getLineNumber());

            ConditionUtils.addCondition(conditions,"ITM_CODE",searchPickupLine.getItemCode());
            ConditionUtils.addCondition(conditions,"PICK_HE_NO",searchPickupLine.getActualHeNo());
            ConditionUtils.addCondition(conditions,"PICK_ST_BIN",searchPickupLine.getPickedStorageBin());
            ConditionUtils.addCondition(conditions,"PICK_PACK_BARCODE",searchPickupLine.getPickedPackCode());
            ConditionUtils.addCondition(conditions,"ASS_PICKER_ID",searchPickupLine.getAssignedPickerId());
            ConditionUtils.addCondition(conditions,"LEVEL_ID",searchPickupLine.getLevelId());

            ConditionUtils.numericConditions(conditions,"OB_ORD_TYP_ID",searchPickupLine.getOutboundOrderTypeId());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchPickupLine.getStatusId());

            ConditionUtils.addCondition(conditions,"SALES_ORDER_NUMBER",searchPickupLine.getSalesOrderNumber());
            ConditionUtils.addDateCondition(conditions, "PICK_CNF_ON", searchPickupLine.getFromPickConfirmedOn(), searchPickupLine.getToPickConfirmedOn());

            ConditionUtils.addCondition(conditions,"MFR_NAME",searchPickupLine.getManufacturerName());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            // Encode the result as PickupLine objects
            Encoder<PickupLine> pickupLineEncoder = Encoders.bean(PickupLine.class);
            Dataset<PickupLine> dataSet = data.as(pickupLineEncoder);
            return dataSet.collectAsList();

        } catch (Exception e) {
            log.error("Find PickupLine Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     * @param searchInventoryMovementV2
     * @return
     * @throws ParseException
     */
    public List<InventoryMovementV2> findInventoryMovement(SearchInventoryMovementV2 searchInventoryMovementV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "imv.LANG_ID as languageId, "
                    + "imv.C_ID as companyCodeId, "
                    + "imv.PLANT_ID as plantId, "
                    + "imv.WH_ID as warehouseId, "
                    + "imv.MVT_TYP_ID as movementType, "
                    + "imv.SUB_MVT_TYP_ID as submovementType, "
                    + "imv.PAL_CODE as palletCode, "
                    + "imv.CASE_CODE as caseCode, "
                    + "imv.PACK_BARCODE as packBarcodes, "
                    + "imv.ITM_CODE as itemCode, "
                    + "imv.VAR_ID as variantCode, "
                    + "imv.VAR_SUB_ID as variantSubCode, "
                    + "imv.STR_NO as batchSerialNumber, "
                    + "imv.MVT_DOC_NO as movementDocumentNo, "
                    + "imv.MFR_PART as manufacturerName, "
                    + "imv.ST_BIN as storageBin, "
                    + "imv.STR_MTD as storageMethod, "
                    + "imv.TEXT as description, "
                    + "imv.STCK_TYP_ID as stockTypeId, "
                    + "imv.SP_ST_IND_ID as specialStockIndicator, "
                    + "imv.MVT_QTY_VAL as movementQtyValue, "
                    + "imv.MVT_QTY as movementQty, "
                    + "imv.BAL_OH_QTY as balanceOHQty, "
                    + "imv.MVT_UOM as inventoryUom, "
                    + "imv.REF_DOC_NO as refDocNumber, "
                    + "imv.REF_FIELD_1 as referenceField1, "
                    + "imv.REF_FIELD_2 as referenceField2, "
                    + "imv.REF_FIELD_3 as referenceField3, "
                    + "imv.REF_FIELD_4 as referenceField4, "
                    + "imv.REF_FIELD_5 as referenceField5, "
                    + "imv.REF_FIELD_6 as referenceField6, "
                    + "imv.REF_FIELD_7 as referenceField7, "
                    + "imv.REF_FIELD_8 as referenceField8, "
                    + "imv.REF_FIELD_9 as referenceField9, "
                    + "imv.REF_FIELD_10 as referenceField10, "
                    + "imv.IS_DELETED as deletionIndicator, "
                    + "imv.IM_CTD_BY as createdBy, "
                    + "imv.IM_CTD_ON as createdOn, "
                    + "imv.C_TEXT as companyDescription, "
                    + "imv.PLANT_TEXT as plantDescription, "
                    + "imv.WH_TEXT as warehouseDescription, "
                    + "imv.BARCODE_ID as barcodeId "
                    + "FROM tblinventorymovement imv ";
//                "JOIN tblcompanyid cDesc ON imv.C_ID = cDesc.C_ID AND imv.LANG_ID = cDesc.LANG_ID " +
//                "JOIN tblplantid pDesc ON imv.C_ID = pDesc.C_ID AND imv.LANG_ID = pDesc.LANG_ID AND imv.PLANT_ID = pDesc.PLANT_ID " +
//                "JOIN tblwarehouseid wDesc ON imv.C_ID = wDesc.C_ID AND imv.LANG_ID = wDesc.LANG_ID AND imv.WH_ID = wDesc.WH_ID " +
//                " WHERE imv.IS_DELETED = 0";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"imv.WH_ID",searchInventoryMovementV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"imv.LANG_ID",searchInventoryMovementV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"imv.C_ID",searchInventoryMovementV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"imv.PLANT_ID",searchInventoryMovementV2.getPlantId());
            ConditionUtils.addCondition(conditions,"imv.ITM_CODE",searchInventoryMovementV2.getItemCode());

            ConditionUtils.numericConditions(conditions,"imv.MVT_TYP_ID",searchInventoryMovementV2.getMovementType());
            ConditionUtils.numericConditions(conditions,"imv.SUB_MVT_TYP_ID",searchInventoryMovementV2.getSubmovementType());

            ConditionUtils.addCondition(conditions,"imv.PACK_BARCODE",searchInventoryMovementV2.getPackBarcodes());
            ConditionUtils.addCondition(conditions,"imv.STR_NO",searchInventoryMovementV2.getBatchSerialNumber());
            ConditionUtils.addCondition(conditions,"imv.MVT_DOC_NO",searchInventoryMovementV2.getMovementDocumentNo());

            ConditionUtils.addDateCondition(conditions, "imv.IM_CTD_ON", searchInventoryMovementV2.getFromCreatedOn(), searchInventoryMovementV2.getToCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE imv.IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE imv.IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<InventoryMovementV2> inventoryMovementEncoder = Encoders.bean(InventoryMovementV2.class);
            Dataset<InventoryMovementV2> dataSetControlGroup = data.as(inventoryMovementEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find InventoryMovement Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param searchInhouseTransferLine
     * @return
     * @throws ParseException
     */
    public List<InhouseTransferLine> findInhouseTransferLines(SearchInhouseTransferLine searchInhouseTransferLine) throws ParseException {
        try {
            String sqlQuery = "SELECT "
                    + "imv.LANG_ID as languageId, "
                    + "imv.C_ID as companyCodeId, "
                    + "imv.PLANT_ID as plantId, "
                    + "imv.WH_ID as warehouseId, "
                    + "imv.TR_NO as transferNumber, "
                    + "imv.SRCE_ITM_CODE as sourceItemCode, "
                    + "imv.SRCE_STCK_TYP_ID as sourceStockTypeId, "
                    + "imv.SRCE_ST_BIN as sourceStorageBin, "
                    + "imv.TGT_ITM_CODE as targetItemCode, "
                    + "imv.TGT_STCK_TYP_ID as targetStockTypeId, "
                    + "imv.TGT_ST_BIN as targetStorageBin, "
                    + "imv.TR_ORD_QTY as transferOrderQty, "
                    + "imv.TR_CNF_QTY as transferConfirmedQty, "
                    + "imv.TR_UOM as transferUom, "
                    + "imv.PAL_CODE as palletCode, "
                    + "imv.CASE_CODE as caseCode, "
                    + "imv.PACK_BARCODE as packBarcodes, "
                    + "imv.SP_ST_IND_ID as specialStockIndicatorId, "
                    + "imv.STATUS_ID as statusId, "
                    + "imv.BARCODE_ID as barcodeId, "
                    + "imv.REF_FIELD_1 as referenceField1, "
                    + "imv.REF_FIELD_2 as referenceField2, "
                    + "imv.REF_FIELD_3 as referenceField3, "
                    + "imv.REF_FIELD_4 as referenceField4, "
                    + "imv.REF_FIELD_5 as referenceField5, "
                    + "imv.REF_FIELD_6 as referenceField6, "
                    + "imv.REF_FIELD_7 as referenceField7, "
                    + "imv.REF_FIELD_8 as referenceField8, "
                    + "imv.REF_FIELD_9 as referenceField9, "
                    + "imv.REF_FIELD_10 as referenceField10, "
                    + "imv.IS_DELETED as deletionIndicator, "
                    + "imv.REMARK as remarks, "
                    + "imv.IT_CTD_BY as createdBy, "
                    + "imv.IT_CTD_ON as createdOn, "
                    + "imv.IT_CNF_BY as confirmedBy, "
                    + "imv.IT_CNF_ON as confirmedOn, "
                    + "imv.IT_UTD_BY as updatedBy, "
                    + "imv.IT_UTD_ON as updatedOn, "
                    + "imv.C_TEXT as companyDescription, "
                    + "imv.PLANT_TEXT as plantDescription, "
                    + "imv.WH_TEXT as warehouseDescription, "
                    + "imv.SRCE_STCK_TYP_TEXT as sourceStockTypeDescription, "
                    + "imv.TGT_STCK_TYP_TEXT as targetStockTypeDescription, "
                    + "imv.MFR_NAME as manufacturerName "
//                + "cDesc.C_TEXT as companyDescription, "
//                + "pDesc.PLANT_TEXT as plantDescription, "
//                + "wDesc.WH_TEXT as warehouseDescription "
                    + "FROM tblinhousetransferline imv " ;
//                + "JOIN tblcompanyid cDesc ON imv.C_ID = cDesc.C_ID AND imv.LANG_ID = cDesc.LANG_ID "
//                + "JOIN tblplantid pDesc ON imv.C_ID = pDesc.C_ID AND imv.LANG_ID = pDesc.LANG_ID AND imv.PLANT_ID = pDesc.PLANT_ID "
//                + "JOIN tblwarehouseid wDesc ON imv.C_ID = wDesc.C_ID AND imv.LANG_ID = wDesc.LANG_ID AND imv.WH_ID = wDesc.WH_ID "
//                + "WHERE imv.IS_DELETED = 0 ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",searchInhouseTransferLine.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",searchInhouseTransferLine.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchInhouseTransferLine.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",searchInhouseTransferLine.getWarehouseId());
            ConditionUtils.addCondition(conditions,"TR_NO",searchInhouseTransferLine.getTransferNumber());
            ConditionUtils.addCondition(conditions,"SRCE_ITM_CODE",searchInhouseTransferLine.getSourceItemCode());

            ConditionUtils.numericConditions(conditions,"SRCE_STCK_TYP_ID",searchInhouseTransferLine.getSourceStockTypeId());
            ConditionUtils.addCondition(conditions,"SRCE_ST_BIN",searchInhouseTransferLine.getSourceStorageBin());
            ConditionUtils.addCondition(conditions,"TGT_ITM_CODE",searchInhouseTransferLine.getTargetItemCode());

            ConditionUtils.numericConditions(conditions,"TGT_STCK_TYP_ID",searchInhouseTransferLine.getTargetStockTypeId());
            ConditionUtils.addCondition(conditions,"TGT_ST_BIN",searchInhouseTransferLine.getTargetStorageBin());

            ConditionUtils.doubleConditions(conditions,"TR_CNF_QTY",searchInhouseTransferLine.getTransferConfirmedQty());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",searchInhouseTransferLine.getPackBarcodes());

            ConditionUtils.doubleConditions(conditions,"AVAILABLE_QTY",searchInhouseTransferLine.getAvailableQty());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchInhouseTransferLine.getStatusId());

            ConditionUtils.addCondition(conditions,"REMARK",searchInhouseTransferLine.getRemarks());
            ConditionUtils.addCondition(conditions,"IT_CTD_BY",searchInhouseTransferLine.getCreatedBy());
            ConditionUtils.addCondition(conditions,"IT_CNF_BY",searchInhouseTransferLine.getConfirmedBy());

            ConditionUtils.addDateCondition(conditions, "IT_CTD_ON", searchInhouseTransferLine.getStartCreatedOn(), searchInhouseTransferLine.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "IT_CNF_ON", searchInhouseTransferLine.getStartConfirmedOn(), searchInhouseTransferLine.getEndConfirmedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE imv.IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE imv.IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            // Encode the result as InhouseTransferLine objects
            Encoder<InhouseTransferLine> inhouseTransferLineEncoder = Encoders.bean(InhouseTransferLine.class);
            Dataset<InhouseTransferLine> dataSet = data.as(inhouseTransferLineEncoder);
            return dataSet.collectAsList();

        } catch (Exception e) {
            log.error("Find InhouseTransferLine Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findInventoryV2
     * @return
     * @throws ParseException
     */
    public List<InventoryV2> findInventoryV2(FindInventoryV2 findInventoryV2) throws ParseException {

        try {
            String sqlQuery = "Select "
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

                    // V2 fields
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
                    + "FROM tblinventory  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findInventoryV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",findInventoryV2.getPackBarcodes());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findInventoryV2.getItemCode());
            ConditionUtils.addCondition(conditions,"ST_BIN",findInventoryV2.getStorageBin());
            ConditionUtils.addCondition(conditions,"ST_SEC_ID",findInventoryV2.getStorageSectionId());

            ConditionUtils.numericConditions(conditions,"STCK_TYP_ID",findInventoryV2.getStockTypeId());
            ConditionUtils.numericConditions(conditions,"SP_ST_IND_ID",findInventoryV2.getSpecialStockIndicatorId());
            ConditionUtils.numericConditions(conditions,"BIN_CL_ID",findInventoryV2.getBinClassId());

            ConditionUtils.addCondition(conditions,"TEXT",findInventoryV2.getDescription());

            ConditionUtils.addCondition(conditions,"LANG_ID",findInventoryV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findInventoryV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findInventoryV2.getPlantId());
            ConditionUtils.addCondition(conditions,"BARCODE_ID",findInventoryV2.getBarcodeId());
            ConditionUtils.addCondition(conditions,"MFR_CODE",findInventoryV2.getManufacturerCode());
            ConditionUtils.addCondition(conditions,"MFR_NAME",findInventoryV2.getManufacturerName());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findInventoryV2.getReferenceDocumentNo());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0 AND GROUP BY itm_code, mfr_name, st_bin, " +
                        " LANG_ID, C_ID, PLANT_ID, WH_ID, PAL_CODE, CASE_CODE, PACK_BARCODE, " +
                        " VAR_ID, VAR_SUB_ID, STR_NO, STCK_TYP_ID, SP_ST_IND_ID, REF_ORD_NO, " +
                        " STR_MTD, BIN_CL_ID, TEXT, INV_UOM, MFR_DATE, EXP_DATE, IS_DELETED, " +
                        " REF_FIELD_1, REF_FIELD_2, REF_FIELD_3, REF_FIELD_5, REF_FIELD_6, " +
                        " REF_FIELD_7, REF_FIELD_8, REF_FIELD_9, REF_FIELD_10, IU_CTD_BY, " +
                        " IU_CTD_ON, UTD_BY, UTD_ON, MFR_CODE, BARCODE_ID, CBM, CBM_UNIT, " +
                        " CBM_PER_QTY, MFR_NAME, LEVEL_ID, ORIGIN, BRAND, REF_DOC_NO, " +
                        " C_TEXT, PLANT_TEXT, WH_TEXT, STATUS_TEXT, STCK_TYP_TEXT AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 AND GROUP BY itm_code, mfr_name, st_bin, " +
                        " LANG_ID, C_ID, PLANT_ID, WH_ID, PAL_CODE, CASE_CODE, PACK_BARCODE, " +
                        " VAR_ID, VAR_SUB_ID, STR_NO, STCK_TYP_ID, SP_ST_IND_ID, REF_ORD_NO, " +
                        " STR_MTD, BIN_CL_ID, TEXT, INV_UOM, MFR_DATE, EXP_DATE, IS_DELETED, " +
                        " REF_FIELD_1, REF_FIELD_2, REF_FIELD_3, REF_FIELD_5, REF_FIELD_6, " +
                        " REF_FIELD_7, REF_FIELD_8, REF_FIELD_9, REF_FIELD_10, IU_CTD_BY, " +
                        " IU_CTD_ON, UTD_BY, UTD_ON, MFR_CODE, BARCODE_ID, CBM, CBM_UNIT, " +
                        " CBM_PER_QTY, MFR_NAME, LEVEL_ID, ORIGIN, BRAND, REF_DOC_NO, " +
                        " C_TEXT, PLANT_TEXT, WH_TEXT, STATUS_TEXT, STCK_TYP_TEXT ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<InventoryV2> inventoryV2Encoder = Encoders.bean(InventoryV2.class);
            Dataset<InventoryV2> datasetControlGroup = data.as(inventoryV2Encoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find InventoryV2 Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findPutAwayLineV2
     * @return
     * @throws ParseException
     */
    public List<PutAwayLineV2> findPutAwayLineV2(FindPutAwayLineV2 findPutAwayLineV2) throws ParseException {

        try {
            String sqlQuery = "Select "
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
                    + "IS_DELETED as deletionIndicator,"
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
                    + "From tblputawayline  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findPutAwayLineV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"GR_NO",findPutAwayLineV2.getGoodsReceiptNo());
            ConditionUtils.addCondition(conditions,"PRE_IB_NO",findPutAwayLineV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findPutAwayLineV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PA_NO",findPutAwayLineV2.getPutAwayNumber());

            ConditionUtils.numericConditions(conditions,"IB_LINE_NO",findPutAwayLineV2.getLineNo());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findPutAwayLineV2.getStatusId());

            ConditionUtils.addCondition(conditions,"ITM_CODE",findPutAwayLineV2.getItemCode());
            ConditionUtils.addCondition(conditions,"PROP_ST_BIN",findPutAwayLineV2.getProposedStorageBin());
            ConditionUtils.addCondition(conditions,"CNF_ST_BIN",findPutAwayLineV2.getConfirmedStorageBin());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",findPutAwayLineV2.getPackBarCodes());

            ConditionUtils.addDateCondition(conditions, "PA_CNF_ON", findPutAwayLineV2.getFromConfirmedDate(), findPutAwayLineV2.getToConfirmedDate());
            ConditionUtils.addDateCondition(conditions, "PA_CTD_ON", findPutAwayLineV2.getFromCreatedDate(), findPutAwayLineV2.getToCreatedDate());


            ConditionUtils.addCondition(conditions,"LANG_ID",findPutAwayLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findPutAwayLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findPutAwayLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"BARCODE_ID",findPutAwayLineV2.getBarcodeId());
            ConditionUtils.addCondition(conditions,"MFR_CODE",findPutAwayLineV2.getManufacturerCode());
            ConditionUtils.addCondition(conditions,"MFR_NAME",findPutAwayLineV2.getManufacturerName());
            ConditionUtils.addCondition(conditions,"ORIGIN",findPutAwayLineV2.getOrigin());
            ConditionUtils.addCondition(conditions,"BRAND",findPutAwayLineV2.getBrand());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PutAwayLineV2> putAwayLineEncoder = Encoders.bean(PutAwayLineV2.class);
            Dataset<PutAwayLineV2> datasetControlGroup = data.as(putAwayLineEncoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PutAwayLine Spark Exception : " + e.toString());
            throw e;
        }

    }

    /**
     *
     * @param findPeriodicHeaderV2
     * @return
     * @throws ParseException
     */
    public List<PeriodicHeaderV2> findPeriodicHeaderV2(FindPeriodicHeaderV2 findPeriodicHeaderV2) throws ParseException {

        try {
            String sqlQuery = "Select "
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
                    + "From tblperiodicheader  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findPeriodicHeaderV2.getWarehouseId());
            ConditionUtils.numericConditions(conditions,"CC_TYP_ID",findPeriodicHeaderV2.getCycleCountTypeId());
            ConditionUtils.addCondition(conditions,"CC_NO",findPeriodicHeaderV2.getCycleCountNo());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findPeriodicHeaderV2.getHeaderStatusId());
            ConditionUtils.addCondition(conditions,"CC_CTD_BY",findPeriodicHeaderV2.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "CC_CTD_ON", findPeriodicHeaderV2.getStartCreatedOn(), findPeriodicHeaderV2.getEndCreatedOn());

            ConditionUtils.addCondition(conditions,"LANG_ID",findPeriodicHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findPeriodicHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findPeriodicHeaderV2.getPlantId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);


            Encoder<PeriodicHeaderV2> periodicHeaderEncoder = Encoders.bean(PeriodicHeaderV2.class);
            Dataset<PeriodicHeaderV2> datasetControlGroup = data.as(periodicHeaderEncoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PeriodicHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param searchPerpetualHeaderV2
     * @return
     * @throws ParseException
     */
    //FindPerpetualHeader
    public List<PerpetualHeader> findPerpetualHeader(SearchPerpetualHeaderV2 searchPerpetualHeaderV2) throws ParseException {

        try {
            String sqlQuery =  "SELECT " +
                    "LANG_ID as languageId," +
                    "C_ID as companyCodeId," +
                    "PLANT_ID as plantId," +
                    "WH_ID as warehouseId," +
                    "CC_TYP_ID as cycleCountTypeId," +
                    "CC_NO as cycleCountNo," +
                    "MVT_TYP_ID as movementTypeId," +
                    "SUB_MVT_TYP_ID as subMovementTypeId," +
                    "STATUS_ID as statusId," +
                    "REF_FIELD_1 as referenceField1," +
                    "REF_FIELD_2 as referenceField2," +
                    "REF_FIELD_3 as referenceField3," +
                    "REF_FIELD_4 as referenceField4," +
                    "REF_FIELD_5 as referenceField5," +
                    "REF_FIELD_6 as referenceField6," +
                    "REF_FIELD_7 as referenceField7," +
                    "REF_FIELD_8 as referenceField8," +
                    "REF_FIELD_9 as referenceField9," +
                    "REF_FIELD_10 as referenceField10," +
                    "IS_DELETED as deletionIndicator," +
                    "CC_CTD_BY as createdBy," +
                    "CC_CTD_ON as createdOn," +
                    "CC_CNT_BY as countedBy," +
                    "CC_CNT_ON as countedOn," +
                    "CC_CNF_BY as confirmedBy," +
                    "CC_CNF_ON as confirmedOn," +
                    "C_TEXT as companyDescription," +
                    "PLANT_TEXT as plantDescription," +
                    "WH_TEXT as warehouseDescription," +
                    "STATUS_TEXT as statusDescription," +
                    "MIDDLEWARE_ID as middlewareId," +
                    "MIDDLEWARE_TABLE as middlewareTable," +
                    "REF_DOC_TYPE as referenceDocumentType," +
                    "REF_CC_NO as referenceCycleCountNo " +
                    "FROM tblperpetualheader  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",searchPerpetualHeaderV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",searchPerpetualHeaderV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchPerpetualHeaderV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",searchPerpetualHeaderV2.getWarehouseId());

            ConditionUtils.numericConditions(conditions,"CC_TYP_ID",searchPerpetualHeaderV2.getCycleCountTypeId());
            ConditionUtils.addCondition(conditions,"CC_NO",searchPerpetualHeaderV2.getCycleCountNo());
            ConditionUtils.numericConditions(conditions,"PARTNER_CODE",searchPerpetualHeaderV2.getMovementTypeId());
            ConditionUtils.numericConditions(conditions,"SUB_MVT_TYP_ID",searchPerpetualHeaderV2.getSubMovementTypeId());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchPerpetualHeaderV2.getStatusId());

            ConditionUtils.addCondition(conditions,"CC_CTD_BY",searchPerpetualHeaderV2.getCreatedBy());

            ConditionUtils.addDateCondition(conditions, "CC_CTD_ON", searchPerpetualHeaderV2.getStartCreatedOn(), searchPerpetualHeaderV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PerpetualHeader> perpetualHeaderEncoder = Encoders.bean(PerpetualHeader.class);
            Dataset<PerpetualHeader> perpetualHeaderDataset = data.as(perpetualHeaderEncoder);
            return perpetualHeaderDataset.collectAsList();

        } catch (Exception e) {
            log.error("Find PerpetualHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findInboundLineV2
     * @return
     * @throws ParseException
     */
    public List<InboundLineV2> findInboundLineV2(FindInboundLineV2 findInboundLineV2) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "REF_DOC_NO as refDocNumber, "
                    + "IB_LINE_NO as [lineNo], "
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
                    + "From tblinboundline  ";

            List<String> conditions = new ArrayList<>();


            ConditionUtils.addCondition(conditions,"WH_ID",findInboundLineV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"REF_FIELD_1",findInboundLineV2.getReferenceField1());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findInboundLineV2.getStatusId());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findInboundLineV2.getItemCode());
            ConditionUtils.addCondition(conditions,"MFR_PART",findInboundLineV2.getManufacturerPartNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findInboundLineV2.getRefDocNumber());

            ConditionUtils.addDateCondition(conditions, "IB_CNF_ON", findInboundLineV2.getStartConfirmedOn(), findInboundLineV2.getEndConfirmedOn());
            ConditionUtils.addDateCondition(conditions, "CTD_ON", findInboundLineV2.getStartCreatedOn(), findInboundLineV2.getEndCreatedOn());


            ConditionUtils.addCondition(conditions,"LANG_ID",findInboundLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findInboundLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findInboundLineV2.getPlantId());

            ConditionUtils.addCondition(conditions,"SOURCE_BRANCH_CODE",findInboundLineV2.getSourceBranchCode());
            ConditionUtils.addCondition(conditions,"SOURCE_COMPANY_CODE",findInboundLineV2.getSourceCompanyCode());
            ConditionUtils.addCondition(conditions,"MFR_NAME",findInboundLineV2.getManufactureName());

            ConditionUtils.numericConditions(conditions,"IB_ORD_TYP_ID",findInboundLineV2.getInboundOrderTypeId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<InboundLineV2> inboundLineEncoder = Encoders.bean(InboundLineV2.class);
            Dataset<InboundLineV2> datasetControlGroup = data.as(inboundLineEncoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find InboundLine Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     * @return
     * @throws ParseException
     */
    public List<InhouseTransferHeader> getAllInhouseTransferHeader() throws ParseException {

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
                    + "From tblinhousetransferheader  ";

            List<String> conditions = new ArrayList<>();

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<InhouseTransferHeader> inhouseTransferHeaderEncoder = Encoders.bean(InhouseTransferHeader.class);
            Dataset<InhouseTransferHeader> datasetControlGroup = data.as(inhouseTransferHeaderEncoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find InhouseTransferHeader Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findStockReport
     * @return
     * @throws ParseException
     */
    public List<StockReport> getStockReport(FindStockReport findStockReport) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "ITM_CODE as itemCode, "
                    + "MFR_CODE as manufacturerSKU, "
//                + " as itemText, "
                    + "INV_QTY as onHandQty, "
//                + " as damageQty, "           //------> no column names in tblinventory
//                + " as holdQty, "
//                + " as availableQty, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "BARCODE_ID as barcodeId, "
                    + "MFR_NAME as manufacturerName "
                    + "FROM tblinventory ";


            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findStockReport.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findStockReport.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findStockReport.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findStockReport.getWarehouseId());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findStockReport.getItemCode());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<StockReport> stockReportEncoder = Encoders.bean(StockReport.class);
            Dataset<StockReport> datasetControlGroup = data.as(stockReportEncoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find StockReport Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param searchOrderStatusReport
     * @return
     * @throws ParseException
     */
    public List<OrderStatusReport> findOrderStatusReport(SearchOrderStatusReport searchOrderStatusReport) throws ParseException {

        try {
            String sqlQuery = "SELECT"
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
                    // + " as percentageOfDelivered, "// <-------------------
                    + "STATUS_ID as statusId, "
                    + "ORDER_TYPE as orderType, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
                    + "ITM_CODE as itemCode, "
                    + "REF_DOC_NO as refDocNumber"
                    + "FROM tbloutboundline ";

//        orderStatusReportQuery = orderStatusReportQuery.withColumn("percentageOfDelivered",
//                functions.expr("(DLV_QTY / ORD_QTY) * 100"));

            List<String> conditions = new ArrayList<>();

            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchOrderStatusReport.getStatusId());
            ConditionUtils.addCondition(conditions,"LANG_ID",searchOrderStatusReport.getLanguageId());

            ConditionUtils.addCondition(conditions,"C_ID",searchOrderStatusReport.getCompanyCodeId());

            ConditionUtils.addCondition(conditions,"PLANT_ID",searchOrderStatusReport.getPlantId());

            ConditionUtils.addCondition(conditions,"WH_ID",searchOrderStatusReport.getWarehouseId());

            ConditionUtils.addCondition(conditions,"PARTNER_CODE",searchOrderStatusReport.getPartnerCode());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",searchOrderStatusReport.getRefDocNumber());

            ConditionUtils.addCondition(conditions,"REF_FIELD_1",searchOrderStatusReport.getOrderType());
            ConditionUtils.addCondition(conditions,"ITM_CODE",searchOrderStatusReport.getItemCode());

            ConditionUtils.addDateCondition(conditions, "DLV_CNF_ON", searchOrderStatusReport.getFromDeliveryDate(), searchOrderStatusReport.getToDeliveryDate());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<OrderStatusReport> OrderStatusReportEncoder = Encoders.bean(OrderStatusReport.class);
            Dataset<OrderStatusReport> dataSetControlGroup = data.as(OrderStatusReportEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find OrderStatusReport Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     * @param searchPerpetualLineV2
     * @return
     * @throws ParseException
     */
    public List<PerpetualLineV2> findPerpetualLine(SearchPerpetualLineV2 searchPerpetualLineV2) throws ParseException {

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
                    + "From tblperpetualline  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",searchPerpetualLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",searchPerpetualLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchPerpetualLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",searchPerpetualLineV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"CC_NO",searchPerpetualLineV2.getCycleCountNo());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",searchPerpetualLineV2.getLineStatusId());
            ConditionUtils.addCondition(conditions,"COUNTER_ID",searchPerpetualLineV2.getCycleCounterId());
            ConditionUtils.addCondition(conditions,"ITM_CODE",searchPerpetualLineV2.getItemCode());
            ConditionUtils.addCondition(conditions,"ST_BIN",searchPerpetualLineV2.getStorageBin());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",searchPerpetualLineV2.getPackBarcodes());

            ConditionUtils.addDateCondition(conditions, "CC_CTD_ON", searchPerpetualLineV2.getStartCreatedOn(), searchPerpetualLineV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PerpetualLineV2> perpetualLineV2Encoder = Encoders.bean(PerpetualLineV2.class);
            Dataset<PerpetualLineV2> dataSetPerpetualLineV2 = data.as(perpetualLineV2Encoder);
            return dataSetPerpetualLineV2.collectAsList();

        } catch (Exception e) {
            log.error("Find PerpetualLineV2 Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findPeriodicLineV2
     * @return
     * @throws ParseException
     */
    public List<PeriodicLineV2> findPeriodicLine(FindPeriodicLineV2 findPeriodicLineV2) throws ParseException {

        try {
            String sqlQuery = "Select "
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
                    + "From tblperiodicline  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findPeriodicLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findPeriodicLineV2.getCompanyCode());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findPeriodicLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findPeriodicLineV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"CC_NO",findPeriodicLineV2.getCycleCountNo());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findPeriodicLineV2.getLineStatusId());
            ConditionUtils.addCondition(conditions,"COUNTER_ID",findPeriodicLineV2.getCycleCounterId());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findPeriodicLineV2.getItemCode());
            ConditionUtils.addCondition(conditions,"ST_BIN",findPeriodicLineV2.getStorageBin());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",findPeriodicLineV2.getPackBarcodes());
            if( findPeriodicLineV2.getStockTypeId() != null &&  !findPeriodicLineV2.getStockTypeId().isEmpty()) {
                List<String> stockTypeString = findPeriodicLineV2.getStockTypeId().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "STCK_TYP_ID", stockTypeString);
            }
            ConditionUtils.addCondition(conditions,"REF_FIELD_9",findPeriodicLineV2.getReferenceField9());
            ConditionUtils.addCondition(conditions,"REF_FIELD_10",findPeriodicLineV2.getReferenceField10());
            ConditionUtils.addCondition(conditions,"MFR_NAME",findPeriodicLineV2.getManufactureName());

            ConditionUtils.addDateCondition(conditions, "CC_CTD_ON", findPeriodicLineV2.getStartCreatedOn(), findPeriodicLineV2.getEndCreatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PeriodicLineV2> periodicLineV2Encoder = Encoders.bean(PeriodicLineV2.class);
            Dataset<PeriodicLineV2> datasetControlGroup = data.as(periodicLineV2Encoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PeriodicLine Spark Exception : " + e.toString());
            throw e;
        }
    }


    /**
     *
     * @param findPreOutBoundLineV2
     * @return
     * @throws ParseException
     */
    public List<PreOutBoundLineV2> findPreOutBoundLine(FindPreOutBoundLineV2 findPreOutBoundLineV2) throws ParseException {

        try {
            String sqlQuery = "Select "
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
                    + "From tblpreoutboundline  " ;

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",findPreOutBoundLineV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"LANG_ID",findPreOutBoundLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findPreOutBoundLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findPreOutBoundLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findPreOutBoundLineV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PRE_OB_NO",findPreOutBoundLineV2.getPreOutboundNo());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findPreOutBoundLineV2.getLineNumber());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findPreOutBoundLineV2.getItemCode());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PreOutBoundLineV2> preOutBoundLineV2Encoder = Encoders.bean(PreOutBoundLineV2.class);
            Dataset<PreOutBoundLineV2> datasetControlGroup = data.as(preOutBoundLineV2Encoder);
            return datasetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find PreOutBoundLine Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findStagingLineV2
     * @return
     * @throws ParseException
     */
    public List<StagingLineV2> findStagingLineV2(FindStagingLineV2 findStagingLineV2) throws ParseException {

        try {
            String sqlQuery =  "SELECT " +
                    " LANG_ID as languageId, " +
                    " C_ID as companyCode, " +
                    " PLANT_ID as plantId, " +
                    " WH_ID as warehouseId, " +
                    " PRE_IB_NO as preInboundNo, " +
                    " REF_DOC_NO as refDocNumber, " +
                    "STG_NO as stagingNo, " +
                    "PAL_CODE as palletCode," +
                    "CASE_CODE as caseCode, " +
                    "IB_LINE_NO as [lineNo], " +
                    "ITM_CODE as itemCode, " +
                    "IB_ORD_TYP_ID as inboundOrderTypeId, " +
                    "VAR_ID as variantCode, " +
                    "VAR_SUB_ID as variantSubCode, " +
                    "STR_NO as batchSerialNumber, " +
                    "STCK_TYP_ID as stockTypeId, " +
                    "SP_ST_IND_ID as specialStockIndicatorId, " +
                    "ST_MTD as storageMethod, " +
                    "STATUS_ID as statusId, " +
                    "PARTNER_CODE as businessPartnerCode, " +
                    "CONT_NO as containerNo, " +
                    "INV_NO as invoiceNo, " +
                    "ORD_QTY as orderQty, " +
                    "ORD_UOM as orderUom, " +
                    "ITM_PAL_QTY as itemQtyPerPallet, " +
                    "ITM_CASE_QTY as itemQtyPerCase, " +
                    "ASS_USER_ID as assignedUserId, " +
                    "ITEM_TEXT as itemDescription, " +
                    "MFR_PART as manufacturerPartNo, " +
                    "HSN_CODE as hsnCode, " +
                    "VAR_TYP as variantType, " +
                    "SPEC_ACTUAL as specificationActual, " +
                    "ITM_BARCODE as itemBarcode, " +
                    "REF_ORD_NO as referenceOrderNo, " +
                    "REF_ORD_QTY as referenceOrderQty, " +
                    "CROSS_DOCK_ALLOC_QTY as crossDockAllocationQty, " +
                    "REMARK as remarks, " +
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
                    "ST_CTD_BY as createdBy, " +
                    "ST_CTD_ON as createdOn, " +
                    "ST_UTD_BY as updatedBy, " +
                    "ST_UTD_ON as updatedOn, " +
                    "ST_CNF_BY as confirmedBy, " +
                    "ST_CNF_ON as confirmedOn, " +
                    "C_TEXT as companyDescription, " +
                    "PLANT_TEXT as plantDescription, " +
                    "WH_TEXT as warehouseDescription, " +
                    "STATUS_TEXT as statusDescription, " +
                    "INV_QTY as inventoryQuantity, " +
                    "MFR_CODE as manufacturerCode, " +
                    "MFR_NAME as manufacturerName, " +
                    "ORIGIN as origin, " +
                    "BRAND as brand, " +
                    "PARTNER_ITEM_BARCODE as partner_item_barcode, " +
                    "REC_ACCEPT_QTY as rec_accept_qty, " +
                    "REC_DAMAGE_QTY as rec_damage_qty, " +
                    "MIDDLEWARE_ID as middlewareId, " +
                    "MIDDLEWARE_HEADER_ID as middlewareHeaderId, " +
                    "MIDDLEWARE_TABLE as middlewareTable, " +
                    "PURCHASE_ORDER_NUMBER as purchaseOrderNumber, " +
                    "MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                    "REF_DOC_TYPE as referenceDocumentType, " +
                    "BRANCH_CODE as branchCode, " +
                    "TRANSFER_ORDER_NO as transferOrderNo, " +
                    "SOURCE_BRANCH_CODE as sourceBranchCode, " +
                    "AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                    "IS_COMPLETED as isCompleted " +
                    "FROM tblstagingline  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findStagingLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findStagingLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findStagingLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findStagingLineV2.getWarehouseId());

            ConditionUtils.addCondition(conditions,"MFR_CODE",findStagingLineV2.getManufacturerCode());

            ConditionUtils.addCondition(conditions,"MFR_NAME",findStagingLineV2.getManufacturerName());

            ConditionUtils.addCondition(conditions,"ORIGIN",findStagingLineV2.getOrigin());
            ConditionUtils.addCondition(conditions,"BRAND",findStagingLineV2.getBrand());
            ConditionUtils.addCondition(conditions,"PRE_IB_NO",findStagingLineV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findStagingLineV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"STG_NO",findStagingLineV2.getStagingNo());
            ConditionUtils.addCondition(conditions,"PAL_CODE",findStagingLineV2.getPalletCode());
            ConditionUtils.addCondition(conditions,"CASE_CODE",findStagingLineV2.getCaseCode());

            ConditionUtils.numericConditions(conditions,"IB_LINE_NO",findStagingLineV2.getLineNo());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findStagingLineV2.getItemCode());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findStagingLineV2.getStatusId());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);


            Encoder<StagingLineV2> stagingLineEncoder = Encoders.bean(StagingLineV2.class);
            Dataset<StagingLineV2> dataSetControlGroup = data.as(stagingLineEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find StagingLine Spark Exception : " + e.toString());
            throw e;
        }
    }


    /**
     *
     * @param findGrLineV2
     * @return
     * @throws ParseException
     */
    public List<GrLineV2> findGrLineV2(FindGrLineV2 findGrLineV2) throws ParseException {

        try {
            String sqlQuery = "SELECT " +
                    " LANG_ID as languageId, " +
                    " C_ID as companyCode, " +
                    " PLANT_ID as plantId, " +
                    " WH_ID as warehouseId, " +
                    " PRE_IB_NO as preInboundNo, " +
                    " REF_DOC_NO as refDocNumber, " +
                    " GR_NO as goodsReceiptNo, " +
                    " PAL_CODE as palletCode," +
                    "CASE_CODE as caseCode, " +
                    " PACK_BARCODE as packBarcodes, " +
                    "IB_LINE_NO as [lineNo], " +
                    "ITM_CODE as itemCode, " +
                    "IB_ORD_TYP_ID as inboundOrderTypeId, " +
                    "VAR_ID as variantCode, " +
                    "VAR_SUB_ID as variantSubCode, " +
                    "STR_NO as batchSerialNumber, " +
                    "STCK_TYP_ID as stockTypeId, " +
                    "SP_ST_IND_ID as specialStockIndicatorId, " +
                    "ST_MTD as storageMethod, " +
                    "STATUS_ID as statusId, " +
                    "PARTNER_CODE as businessPartnerCode, " +
                    "CONT_NO as containerNo, " +
                    "INV_NO as invoiceNo, " +
                    "ITEM_TEXT as itemDescription, " +
                    "MFR_PART as manufacturerPartNo, " +
                    "HSN_CODE as hsnCode, " +
                    "VAR_TYP as variantType, " +
                    "SPEC_ACTUAL as specificationActual, " +
                    "ITM_BARCODE as itemBarcode, " +
                    "ORD_QTY as orderQty, " +
                    "ORD_UOM as orderUom, " +
                    "GR_QTY as goodReceiptQty, " +
                    "GR_UOM as grUom, " +
                    "ACCEPT_QTY as acceptedQty, " +
                    "DAMAGE_QTY as damageQty, " +
                    "QTY_TYPE as quantityType, " +
                    "ASS_USER_ID as assignedUserId, " +
                    "PAWAY_HE_NO as putAwayHandlingEquipment, " +
                    "PA_CNF_QTY as confirmedQty, " +
                    "REM_QTY as remainingQty, " +
                    "REF_ORD_NO as referenceOrderNo, " +
                    "REF_ORD_QTY as referenceOrderQty, " +
                    "CROSS_DOCK_ALLOC_QTY as crossDockAllocationQty, " +
                    "MFR_DATE as manufacturerDate, " +
                    "EXP_DATE as expiryDate, " +
                    "STR_QTY as storageQty, " +
                    "REMARK as remark, " +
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
                    "GR_CTD_BY as createdBy, " +
                    "GR_CTD_ON as createdOn, " +
                    "GR_UTD_BY as updatedBy, " +
                    "GR_UTD_ON as updatedOn, " +
                    "GR_CNF_BY as confirmedBy, " +
                    "GR_CNF_ON as confirmedOn, " +
                    "INV_QTY as inventoryQuantity, " +
                    "BARCODE_ID as barcodeId, " +
                    "CBM as cbm, " +
                    "CBM_UNIT as cbmUnit, " +
                    "MFR_CODE as manufacturerCode, " +
                    "MFR_NAME as manufacturerName, " +
                    "ORIGIN as origin, " +
                    "BRAND as brand, " +
                    "REJ_TYPE as rejectType, " +
                    "REJ_REASON as rejectReason, " +
                    "CBM_QTY as cbmQuantity, " +
                    "C_TEXT as companyDescription, " +
                    "PLANT_TEXT as plantDescription, " +
                    "WH_TEXT as warehouseDescription, " +
                    "ST_BIN_INTM as interimStorageBin, " +
                    "STATUS_TEXT as statusDescription, " +
                    "PURCHASE_ORDER_NUMBER as purchaseOrderNumber, " +
                    "MIDDLEWARE_ID as middlewareId, " +
                    "MIDDLEWARE_HEADER_ID as middlewareHeaderId, " +
                    "MIDDLEWARE_TABLE as middlewareTable, " +
                    "MANUFACTURER_FULL_NAME as manufacturerFullName, " +
                    "REF_DOC_TYPE as referenceDocumentType, " +
                    "BRANCH_CODE as branchCode, " +
                    "TRANSFER_ORDER_NO as transferOrderNo, " +
                    "AMS_SUP_INV as AMSSupplierInvoiceNo, " +
                    "IS_COMPLETED as isCompleted " +
                    "FROM tblgrline  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findGrLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findGrLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findGrLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findGrLineV2.getWarehouseId());

            ConditionUtils.addCondition(conditions,"MFR_CODE",findGrLineV2.getManufacturerCode());

            ConditionUtils.addCondition(conditions,"MFR_NAME",findGrLineV2.getManufacturerName());

            ConditionUtils.addCondition(conditions,"ORIGIN",findGrLineV2.getOrigin());
            ConditionUtils.addCondition(conditions,"BRAND",findGrLineV2.getBrand());
            ConditionUtils.addCondition(conditions,"PRE_IB_NO",findGrLineV2.getPreInboundNo());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findGrLineV2.getRefDocNumber());

            ConditionUtils.addCondition(conditions,"CASE_CODE",findGrLineV2.getCaseCode());

            if(findGrLineV2.getLineNo() != null && !findGrLineV2.getLineNo().isEmpty()) {
                List<String> lineNoString = findGrLineV2.getLineNo().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "IB_LINE_NO", lineNoString);
            }
            ConditionUtils.addCondition(conditions,"ITM_CODE",findGrLineV2.getItemCode());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findGrLineV2.getStatusId());
            ConditionUtils.addCondition(conditions,"ST_BIN_INTM",findGrLineV2.getInterimStorageBin());
            ConditionUtils.addCondition(conditions,"REJ_TYPE",findGrLineV2.getRejectType());
            ConditionUtils.addCondition(conditions,"REJ_REASON",findGrLineV2.getRejectReason());
            ConditionUtils.addCondition(conditions,"PACK_BARCODE",findGrLineV2.getPackBarcodes());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<GrLineV2> grLineEncoder = Encoders.bean(GrLineV2.class);
            Dataset<GrLineV2> dataSetControlGroup = data.as(grLineEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find GrLine Spark Exception : " + e.toString());
            throw e;
        }

    }

    /**
     *
     * @param findQualityLineV2
     * @return
     * @throws ParseException
     */
    public List<QualityLineV2> findQualityLineV2(FindQualityLineV2 findQualityLineV2) throws ParseException {
        try {
            String sqlQuery = "SELECT " +
                    "LANG_ID as languageId," +
                    "C_ID as companyCodeId," +
                    "PLANT_ID as plantId," +
                    "WH_ID as warehouseId," +
                    "PRE_OB_NO as preOutboundNo," +
                    "REF_DOC_NO as refDocNumber," +
                    "PARTNER_CODE as partnerCode," +
                    "OB_LINE_NO as lineNumber ," +
                    "QC_NO as qualityInspectionNo," +
                    "ITM_CODE as itemCode ," +
                    "PICK_HE_NO as actualHeNo ," +
                    "PICK_PACK_BARCODE as pickPackBarCode ," +
                    "OB_ORD_TYP_ID as outboundOrderTypeId ," +
                    "STATUS_ID as statusId ," +
                    "STCK_TYP_ID as stockTypeId ," +
                    "SP_ST_IND_ID as specialStockIndicatorId ," +
                    "ITEM_TEXT as description ," +
                    "MFR_PART as manufacturerPartNo ," +
                    "PACK_MT_NO as packingMaterialNo ," +
                    "VAR_ID as variantCode," +
                    "VAR_SUB_ID as variantSubCode ," +
                    "STR_NO as batchSerialNumber ," +
                    "QC_QTY as qualityQty ," +
                    "PICK_CNF_QTY as pickConfirmQty ," +
                    "QC_UOM as qualityConfirmUom ," +
                    "REJ_QTY as rejectQty ," +
                    "REJ_UOM as rejectUom ," +
                    "REF_FIELD_1 as referenceField1 ," +
                    "REF_FIELD_2 as referenceField2 ," +
                    "REF_FIELD_3 as referenceField3 ," +
                    "REF_FIELD_4 as referenceField4 ," +
                    "REF_FIELD_5 as referenceField5 ," +
                    "REF_FIELD_6 as referenceField6 ," +
                    "REF_FIELD_7 as referenceField7 ," +
                    "REF_FIELD_8 as referenceField8 ," +
                    "REF_FIELD_9 as referenceField9 ," +
                    "REF_FIELD_10 as referenceField10 ," +
                    "IS_DELETED as deletionIndicator ," +
                    "QC_CTD_BY as qualityCreatedBy ," +
                    "QC_CTD_ON as qualityCreatedOn ," +
                    "QC_CNF_BY as qualityConfirmedBy ," +
                    "QC_CNF_ON as qualityConfirmedOn ," +
                    "QC_UTD_BY as qualityUpdatedBy ," +
                    "QC_UTD_ON as qualityUpdatedOn ," +
                    "QC_REV_BY as qualityReversedBy ," +
                    "QC_REV_ON as qualityReversedOn ," +
                    "C_TEXT as companyDescription ," +
                    "PLANT_TEXT as plantDescription ," +
                    "WH_TEXT as warehouseDescription ," +
                    "STATUS_TEXT as statusDescription ," +
                    "PARTNER_ITEM_BARCODE as barcodeId ," +
                    "MIDDLEWARE_ID as middlewareId ," +
                    "MIDDLEWARE_HEADER_ID as middlewareHeaderId ," +
                    "MIDDLEWARE_TABLE as middlewareTable ," +
                    "REF_DOC_TYPE as referenceDocumentType ," +
                    "SALES_INVOICE_NUMBER as salesInvoiceNumber ," +
                    "SUPPLIER_INVOICE_NO as supplierInvoiceNo ," +
                    "SALES_ORDER_NUMBER as salesOrderNumber ," +
                    "MANUFACTURER_FULL_NAME as manufacturerFullName ," +
                    "PICK_LIST_NUMBER as pickListNumber ," +
                    "TOKEN_NUMBER as tokenNumber ," +
                    "MANUFACTURER_NAME as manufacturerName, " +
                    "IMS_SALE_TYP_CODE as imsSaleTypeCode " +
                    "FROM tblqualityline  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findQualityLineV2.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findQualityLineV2.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findQualityLineV2.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findQualityLineV2.getWarehouseId());
            ConditionUtils.addCondition(conditions,"REF_DOC_NO",findQualityLineV2.getRefDocNumber());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findQualityLineV2.getPartnerCode());
            ConditionUtils.addCondition(conditions,"QC_NO",findQualityLineV2.getQualityInspectionNo());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findQualityLineV2.getStatusId());
            ConditionUtils.addCondition(conditions,"PRE_OB_NO",findQualityLineV2.getPreOutboundNo());
            ConditionUtils.numericConditions(conditions,"OB_LINE_NO",findQualityLineV2.getLineNumber());
            ConditionUtils.addCondition(conditions,"ITM_CODE",findQualityLineV2.getItemCode());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<QualityLineV2> QualityLineEncoder = Encoders.bean(QualityLineV2.class);
            Dataset<QualityLineV2> dataSetControlGroup = data.as(QualityLineEncoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find QualityLine Spark Exception : " + e.toString());
            throw e;
        }

    }

    /**
     *
     * @param searchImBasicData1
     * @return
     * @throws ParseException
     */
    public List<ImBasicData1V3> searchImBasicData1(SearchImBasicData1 searchImBasicData1) throws ParseException {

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
                    + "FROM tblimbasicdata1  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",searchImBasicData1.getWarehouseId());
            ConditionUtils.addCondition(conditions,"ITM_CODE",searchImBasicData1.getItemCode());
            ConditionUtils.addCondition(conditions,"TEXT",searchImBasicData1.getDescription());
            if(searchImBasicData1.getItemType() != null && !searchImBasicData1.getItemType().isEmpty()) {
                List<String> itemTypeStrings = searchImBasicData1.getItemType().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "ITM_TYP_ID", itemTypeStrings);
            }
            ConditionUtils.numericConditions(conditions,"ITM_GRP_ID",searchImBasicData1.getItemGroup());
            ConditionUtils.numericConditions(conditions,"SUB_ITM_GRP_ID",searchImBasicData1.getSubItemGroup());
            ConditionUtils.addCondition(conditions,"C_ID",searchImBasicData1.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"MFR_PART",searchImBasicData1.getManufacturerPartNo());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchImBasicData1.getPlantId());
            ConditionUtils.addCondition(conditions,"LANG_ID",searchImBasicData1.getLanguageId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON", searchImBasicData1.getStartCreatedOn(), searchImBasicData1.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "UTD_ON", searchImBasicData1.getStartUpdatedOn(), searchImBasicData1.getEndUpdatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<ImBasicData1V3> imBasicData1Encoder = Encoders.bean(ImBasicData1V3.class);
            Dataset<ImBasicData1V3> dataSetControlGroup = data.as(imBasicData1Encoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find ImBasicData1 Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param searchImBasicData1
     * @return
     * @throws ParseException
     */
    public List<ImBasicData1V3> searchImBasicData1New(SearchImBasicData1 searchImBasicData1) throws ParseException {

        try {
            String sqlQuery = "SELECT "
                    + "UOM_ID as uomId, "
//                + "LANG_ID as languageId, "
                    + "C_ID as companyCodeId, "
                    + "PLANT_ID as plantId, "
                    + "WH_ID as warehouseId, "
                    + "ITM_CODE as itemCode, "
                    + "MFR_PART as manufacturerPartNo, "
                    + "TEXT as description, "
                    + "C_TEXT as companyDescription, "
                    + "PLANT_TEXT as plantDescription, "
                    + "WH_TEXT as warehouseDescription, "
//                + "IS_DELETED as deletionIndicator, "
                    + "CTD_BY as createdBy, "
                    + "CTD_ON as createdOn "
//                + "UTD_BY as updatedBy, "
//                + "UTD_ON as updatedOn "
                    + "FROM tblimbasicdata1  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"WH_ID",searchImBasicData1.getWarehouseId());
            ConditionUtils.addCondition(conditions,"ITM_CODE",searchImBasicData1.getItemCode());
            ConditionUtils.addCondition(conditions,"TEXT",searchImBasicData1.getDescription());
            ConditionUtils.numericConditions(conditions,"ITM_TYP_ID",searchImBasicData1.getItemType());
            ConditionUtils.numericConditions(conditions,"ITM_GRP_ID",searchImBasicData1.getItemGroup());
            if(searchImBasicData1.getSubItemGroup() != null && !searchImBasicData1.getSubItemGroup().isEmpty()) {
                List<String> subItemGroups = searchImBasicData1.getSubItemGroup().stream().map(String::valueOf).collect(Collectors.toList());
                ConditionUtils.addCondition(conditions, "SUB_ITM_GRP_ID", subItemGroups);
            }
            ConditionUtils.addCondition(conditions,"C_ID",searchImBasicData1.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"MFR_PART",searchImBasicData1.getManufacturerPartNo());
            ConditionUtils.addCondition(conditions,"PLANT_ID",searchImBasicData1.getPlantId());
            ConditionUtils.addCondition(conditions,"LANG_ID",searchImBasicData1.getLanguageId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON", searchImBasicData1.getStartCreatedOn(), searchImBasicData1.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "UTD_ON", searchImBasicData1.getStartUpdatedOn(), searchImBasicData1.getEndUpdatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<ImBasicData1V3> imBasicData1Encoder = Encoders.bean(ImBasicData1V3.class);
            Dataset<ImBasicData1V3> dataSetControlGroup = data.as(imBasicData1Encoder);
            return dataSetControlGroup.collectAsList();

        } catch (Exception e) {
            log.error("Find ImBasicData1 Spark Exception : " + e.toString());
            throw e;
        }
    }

    /**
     *
     * @param findBusinessPartner
     * @return
     * @throws ParseException
     */
    // BusinessPartner
    public List<BusinessPartnerV2> findBusinessPartner(FindBusinessPartner findBusinessPartner) throws ParseException {
        try {
            String sqlQuery = "SELECT " +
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
                    " FROM tblbusinesspartner  ";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions,"LANG_ID",findBusinessPartner.getLanguageId());
            ConditionUtils.addCondition(conditions,"C_ID",findBusinessPartner.getCompanyCodeId());
            ConditionUtils.addCondition(conditions,"PLANT_ID",findBusinessPartner.getPlantId());
            ConditionUtils.addCondition(conditions,"WH_ID",findBusinessPartner.getWarehouseId());
            ConditionUtils.addCondition(conditions,"PARTNER_CODE",findBusinessPartner.getPartnerCode());
            ConditionUtils.addCondition(conditions,"PARTNER_NM",findBusinessPartner.getPartnerName());
            ConditionUtils.addCondition(conditions,"CTD_BY",findBusinessPartner.getCreatedBy());
            ConditionUtils.numericConditions(conditions,"PARTNER_TYP",findBusinessPartner.getBusinessPartnerType());
            ConditionUtils.numericConditions(conditions,"STATUS_ID",findBusinessPartner.getStatusId());

            ConditionUtils.addDateCondition(conditions, "CTD_ON", findBusinessPartner.getStartCreatedOn(), findBusinessPartner.getEndCreatedOn());
            ConditionUtils.addDateCondition(conditions, "UTD_ON", findBusinessPartner.getStartUpdatedOn(), findBusinessPartner.getEndUpdatedOn());

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<BusinessPartnerV2> businessPartnerV2Encoder = Encoders.bean(BusinessPartnerV2.class);
            Dataset<BusinessPartnerV2> businessPartnerV2Dataset = data.as(businessPartnerV2Encoder);
            return businessPartnerV2Dataset.collectAsList();

        } catch (Exception e) {
            log.error("Find BusinessPartner Spark Exception : " + e.toString());
            throw e;
        }

    }

//    /**
//     *
//     *
//     * @param findInboundLineV2
//     * @return
//     * @throws Exception
//     */
//    // FindInboundLine
//    public List<com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3> findInboundLine(FindInboundLineV2 findInboundLineV2) throws Exception {
//
//        joined2 = inboundLine.join(
//                inboundHeader,
//                inboundLine.col("REF_DOC_NO").equalTo(inboundHeader.col("REF_DOC_NO")),
//                "left"
//        ).select(
//                inboundLine.col("C_ID").alias("companyCode"),
//                inboundLine.col("PLANT_ID").alias("plantId"),
//                inboundLine.col("LANG_ID").alias("languageId"),
//                inboundLine.col("WH_ID").alias("warehouseId"),
//                inboundLine.col("REF_DOC_NO").alias("refDocNumber"),
//                inboundLine.col("PRE_IB_NO").alias("preInboundNo"),
//                inboundLine.col("IB_LINE_NO").alias("lineNo"),
//                inboundLine.col("ITM_CODE").alias("itemCode"),
//                inboundLine.col("ORD_QTY").alias("orderQty"),
//                inboundLine.col("ORD_UOM").alias("orderUom"),
//                inboundLine.col("ACCEPT_QTY").alias("acceptedQty"),
//                inboundLine.col("DAMAGE_QTY").alias("damageQty"),
//                inboundLine.col("PA_CNF_QTY").alias("putawayConfirmedQty"),
//                inboundLine.col("VAR_QTY").alias("varianceQty"),
//                inboundLine.col("VAR_ID").alias("variantCode"),
//                inboundLine.col("VAR_SUB_ID").alias("variantSubCode"),
//                inboundLine.col("IB_ORD_TYP_ID").alias("inboundOrderTypeId"),
//                inboundLine.col("STCK_TYP_ID").alias("stockTypeId"),
//                inboundLine.col("SP_ST_IND_ID").alias("specialStockIndicatorId"),
//                inboundLine.col("REF_ORD_NO").alias("referenceOrderNo"),
//                inboundLine.col("STATUS_ID").alias("statusId"),
//                inboundLine.col("PARTNER_CODE").alias("vendorCode"),
//                inboundLine.col("EA_DATE").alias("expectedArrivalDate"),
//                inboundLine.col("CONT_NO").alias("containerNo"),
//                inboundLine.col("INV_NO").alias("invoiceNo"),
//                inboundLine.col("TEXT").alias("description"),
//                inboundLine.col("MFR_PART").alias("manufacturerPartNo"),
//                inboundLine.col("HSN_CODE").alias("hsnCode"),
//                inboundLine.col("ITM_BARCODE").alias("itemBarcode"),
//                inboundLine.col("ITM_CASE_QTY").alias("itemCaseQty"),
//                inboundLine.col("CTD_BY").alias("createdBy"),
//                inboundLine.col("CTD_ON").alias("createdOn"),
//                inboundLine.col("UTD_BY").alias("updatedBy"),
//                inboundLine.col("UTD_ON").alias("updatedOn"),
//                inboundLine.col("IB_CNF_BY").alias("confirmedBy"),
//                inboundLine.col("IB_CNF_ON").alias("confirmedOn"),
//                inboundLine.col("C_TEXT").alias("companyDescription"),
//                inboundLine.col("PLANT_TEXT").alias("plantDescription"),
//                inboundLine.col("WH_TEXT").alias("warehouseDescription"),
//                inboundLine.col("STATUS_TEXT").alias("statusDescription"),
//                inboundLine.col("MFR_CODE").alias("manufacturerCode"),
//                inboundLine.col("MFR_NAME").alias("manufacturerName"),
//                inboundLine.col("MIDDLEWARE_ID").alias("middlewareId"),
//                inboundLine.col("MIDDLEWARE_HEADER_ID").alias("middlewareHeaderId"),
//                inboundLine.col("MIDDLEWARE_TABLE").alias("middlewareTable"),
//                inboundLine.col("MANUFACTURER_FULL_NAME").alias("manufacturerFullName"),
//                inboundLine.col("REF_DOC_TYPE").alias("referenceDocumentType"),
//                inboundLine.col("PURCHASE_ORDER_NUMBER").alias("purchaseOrderNumber"),
//                inboundLine.col("SUPPLIER_NAME").alias("supplierName"),
//                inboundLine.col("BRANCH_CODE").alias("branchCode"),
//                inboundLine.col("TRANSFER_ORDER_NO").alias("transferOrderNo"),
//                inboundLine.col("IS_COMPLETED").alias("isCompleted"),
//                inboundHeader.col("SOURCE_BRANCH_CODE").alias("sourceBranch")
//        );
//        joined2 = joined2.distinct();
//
//        if (findInboundLineV2.getCompanyCodeId() != null && !findInboundLineV2.getCompanyCodeId().isEmpty()) {
//            joined2 = joined2.filter(col("companyCode",findInboundLineV2.getCompanyCodeId().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getPlantId() != null && !findInboundLineV2.getPlantId().isEmpty()) {
//            joined2 = joined2.filter(col("plantId",findInboundLineV2.getPlantId().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getLanguageId() != null && !findInboundLineV2.getLanguageId().isEmpty()) {
//            joined2 = joined2.filter(col("languageId",findInboundLineV2.getLanguageId().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getWarehouseId() != null && !findInboundLineV2.getWarehouseId().isEmpty()) {
//            joined2 = joined2.filter(col("warehouseId",findInboundLineV2.getWarehouseId().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getManufacturerPartNo() != null && !findInboundLineV2.getManufacturerPartNo().isEmpty()) {
//            joined2 = joined2.filter(col("manufacturerPartNo",findInboundLineV2.getManufacturerPartNo().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getItemCode() != null && !findInboundLineV2.getItemCode().isEmpty()) {
//            joined2 = joined2.filter(col("itemCode",findInboundLineV2.getItemCode().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getRefDocNumber() != null && !findInboundLineV2.getRefDocNumber().isEmpty()) {
//            joined2 = joined2.filter(col("refDocNumber",findInboundLineV2.getRefDocNumber().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getReferenceField1() != null && !findInboundLineV2.getReferenceField1().isEmpty()) {
//            joined2 = joined2.filter(col("REF_FIELD_1",findInboundLineV2.getReferenceField1().toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getInboundOrderTypeId() != null && !findInboundLineV2.getInboundOrderTypeId().isEmpty()) {
//            List<String> headerOrderTypeStrings = findInboundLineV2.getInboundOrderTypeId().stream().map(String::valueOf).collect(Collectors.toList());
//            joined2 = joined2.filter(col("inboundOrderTypeId",headerOrderTypeStrings.toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getStatusId() != null && !findInboundLineV2.getStatusId().isEmpty()) {
//            List<String> headerStatusIdStrings = findInboundLineV2.getStatusId().stream().map(String::valueOf).collect(Collectors.toList());
//            joined2 = joined2.filter(col("statusId",headerStatusIdStrings.toArray(new String[0]))).toDF();
//        }
//        if (findInboundLineV2.getStartConfirmedOn() != null) {
//            Date startDate = findInboundLineV2.getStartConfirmedOn();
//            startDate = DateUtils.truncate(startDate, Calendar.DAY_OF_MONTH);
//            joined2 = joined2.filter(col("confirmedOn").$greater$eq(dateFormat.format(startDate)));
//        }
//        if (findInboundLineV2.getEndConfirmedOn() != null) {
//            Date endDate = findInboundLineV2.getEndConfirmedOn();
//            endDate = DateUtils.ceiling(endDate, Calendar.DAY_OF_MONTH);
//            joined2 = joined2.filter(col("confirmedOn").$less$eq(dateFormat.format(endDate)));
//        }
//        Encoder<com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3> encJntwebhook = Encoders.bean(com.mnrclara.spark.core.model.Almailem.joinspark.InboundLineV3.class);
//        Dataset<InboundLineV3> dsJntwebhook = joined2.as(encJntwebhook);
//        return dsJntwebhook.collectAsList();
//
//    }


    /**
     * FindInventory
     *
     * @param findInventory
     * @return
     */
    public List<InventoryV3> getInventory(FindInventoryV3 findInventory) {
        try {
            String sqlQuery = "SELECT INV_ID, LANG_ID, C_ID, PLANT_ID, WH_ID, " +
                    "PAL_CODE, CASE_CODE, PACK_BARCODE, ITM_CODE, VAR_ID, VAR_SUB_ID, " +
                    "STR_NO, ST_BIN, STCK_TYP_ID, SP_ST_IND_ID, REF_ORD_NO, STR_MTD, " +
                    "BIN_CL_ID, TEXT, INV_QTY, ALLOC_QTY, INV_UOM, MFR_DATE, EXP_DATE, IS_DELETED, REF_FIELD_1, REF_FIELD_2, " +
                    "REF_FIELD_3, REF_FIELD_4, REF_FIELD_5, REF_FIELD_6, REF_FIELD_7, REF_FIELD_8, REF_FIELD_9, REF_FIELD_10, " +
                    "IU_CTD_BY, IU_CTD_ON, UTD_BY, UTD_ON, MFR_CODE, BARCODE_ID, CBM, level_id, CBM_UNIT, CBM_PER_QTY, MFR_NAME, " +
                    "ORIGIN, BRAND, REF_DOC_NO, C_TEXT, PLANT_TEXT, WH_TEXT, STCK_TYP_TEXT, STATUS_TEXT FROM tblinventory";

            List<String> conditions = new ArrayList<>();

            ConditionUtils.addCondition(conditions, "LANG_ID", findInventory.getLanguageId());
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
            ConditionUtils.addCondition(conditions, "level_id", findInventory.getLevelId());
            if (findInventory.getStockTypeId() != null) {
                ConditionUtils.numericConditions(conditions, "STCK_TYP_ID", findInventory.getStockTypeId());
            }
            if(findInventory.getSpecialStockIndicatorId() != null) {
                ConditionUtils.numericConditions(conditions, "SP_ST_IND_ID", findInventory.getSpecialStockIndicatorId());
            }
            if(findInventory.getBinClassId() != null) {
                ConditionUtils.numericConditions(conditions, "BIN_CL_ID", findInventory.getBinClassId());
            }

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE is_deleted = 0 AND REF_FIELD_4 > 0 AND inv_id in (select max(inv_id) from tblinventory where is_deleted = 0 group by itm_code,mfr_name,st_bin,plant_id,wh_id,c_id,lang_id) AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE is_deleted = 0 AND REF_FIELD_4 > 0 AND inv_id in (select max(inv_id) from tblinventory where is_deleted = 0 group by itm_code,mfr_name,st_bin,plant_id,wh_id,c_id,lang_id)";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<InventoryV3> encJntwebhook = Encoders.bean(InventoryV3.class);
            Dataset<InventoryV3> dsJntwebhook = data.as(encJntwebhook);
            return dsJntwebhook.collectAsList();

        } catch (Exception e) {
            log.error("Find InventoryV3 Spark Exception : " + e.toString());
            throw e;
        }
    }


    /**
     *
     * @param findPutAwayLineV2
     * @return
     */
    public List<PutAwayLine> getPutAwayLine(FindPutAwayLineV2 findPutAwayLineV2) {
        try {
            String sqlQuery = "SELECT C_TEXT, PLANT_TEXT, WH_TEXT, STATUS_TEXT, MFR_NAME, ITM_CODE, REF_DOC_NO, REF_DOC_TYPE, " +
                    "PROP_ST_BIN, CNF_ST_BIN, BARCODE_ID, PA_QTY, PA_CNF_QTY, PA_CNF_BY, PA_CTD_ON, PA_UTD_ON as PA_CNF_ON, AMS_SUP_INV FROM tblputawayline";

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
            ConditionUtils.addDateCondition(conditions, "PA_CTD_ON", findPutAwayLineV2.getFromCreatedDate(), findPutAwayLineV2.getToCreatedDate() );
            ConditionUtils.addDateCondition(conditions, "PA_CNF_ON", findPutAwayLineV2.getFromConfirmedDate(), findPutAwayLineV2.getToConfirmedDate() );

            if (!conditions.isEmpty()) {
                sqlQuery += " WHERE IS_DELETED = 0  AND " + String.join(" AND ", conditions);
            } else {
                sqlQuery += " WHERE IS_DELETED = 0 ";
            }

            Dataset<Row> data =  spark.read()
                    .option("fetchSize", "10000")
                    .option("pushDownloadPredicate", true)
                    .jdbc(jdbcUrl, "(" + sqlQuery + ") as tmp", connProp);
            log.info("JDBC URL -->{}", jdbcUrl);

            Encoder<PutAwayLine> putAwayLineEncoder = Encoders.bean(PutAwayLine.class);
            Dataset<PutAwayLine> dataset = data.as(putAwayLineEncoder);
            return dataset.collectAsList();

        } catch (Exception e) {
            log.error("Find PutAwayLine Spark Exception : " + e.toString());
            throw e;
        }
    }

}

