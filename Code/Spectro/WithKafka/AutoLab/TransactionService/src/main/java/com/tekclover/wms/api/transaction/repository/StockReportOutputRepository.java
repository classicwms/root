package com.tekclover.wms.api.transaction.repository;

import com.tekclover.wms.api.transaction.model.report.StockReportOutput;
import com.tekclover.wms.api.transaction.repository.fragments.StreamableJpaSpecificationRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Repository
@Transactional
public interface StockReportOutputRepository extends JpaRepository<StockReportOutput, Long>,
        JpaSpecificationExecutor<StockReportOutput>,
        StreamableJpaSpecificationRepository<StockReportOutput> {

//    @Transactional
//    @Procedure(procedureName = "sp_stock_report")
//    void updateSpStockReport(
//            @Param("companyCodeId") String companyCodeId,
//            @Param("plantId") String plantId,
//            @Param("languageId") String languageId,
//            @Param("warehouseId") String warehouseId,
//            @Param("itemCode") String itemCode,
//            @Param("manufacturerName") String manufacturerName,
//            @Param("itemText") String itemText,
//            @Param("stockTypeText") String stockTypeText
//    );

    @Modifying
    @Transactional
    @Query(value = "TRUNCATE TABLE tblstockreportoutput", nativeQuery = true)
    void truncateStockReportOutput();

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO tblstockreportoutput " +
            "(C_ID, PLANT_ID, LANG_ID, WH_ID, ITM_CODE, MFR_NAME, " +
            " TEXT, INV_QTY, ALLOC_QTY, TOT_QTY, C_TEXT, PLANT_TEXT, WH_TEXT) " +
            "SELECT " +
            "    b.C_ID, b.PLANT_ID, b.LANG_ID, b.WH_ID, b.ITM_CODE, b.MFR_PART AS MFR_NAME, " +
            "    b.TEXT, " +
            "    COALESCE(inv.invQty,    0) AS INV_QTY, " +
            "    COALESCE(inv.allocQty,  0) AS ALLOC_QTY, " +
            "    COALESCE(inv.totQty,    0) AS TOT_QTY, " +
            "    b.C_TEXT, b.PLANT_TEXT, b.WH_TEXT " +
            "FROM TBLIMBASICDATA1 b " +
            "LEFT JOIN ( " +
            "    SELECT " +
            "        i.C_ID, i.PLANT_ID, i.LANG_ID, i.WH_ID, i.ITM_CODE, i.MFR_NAME, " +
            "        SUM(i.INV_QTY)     AS invQty, " +
            "        SUM(i.ALLOC_QTY)   AS allocQty, " +
            "        SUM(i.REF_FIELD_4) AS totQty " +
            "    FROM tblinventory i " +
            "    INNER JOIN ( " +
            "        SELECT MAX(inv_id) AS inventoryId " +
            "        FROM tblinventory " +
            "        WHERE is_deleted = 0 " +
            "        GROUP BY itm_code, mfr_name, st_bin, plant_id, wh_id, c_id, lang_id " +
            "    ) latest ON i.inv_id = latest.inventoryId " +
            "    WHERE " +
            "        i.IS_DELETED   = 0 " +
            "        AND i.C_ID     = :companyCodeId " +
            "        AND i.PLANT_ID = :plantId " +
            "        AND i.LANG_ID  = :languageId " +
            "        AND i.WH_ID    = :warehouseId " +
            "        AND i.BIN_CL_ID != 3 " +
            "        AND (:binClassId IS NULL OR i.BIN_CL_ID = :binClassId) " +
            "    GROUP BY i.C_ID, i.PLANT_ID, i.LANG_ID, i.WH_ID, i.ITM_CODE, i.MFR_NAME " +
            ") inv " +
            "    ON  inv.C_ID     = b.C_ID " +
            "    AND inv.PLANT_ID = b.PLANT_ID " +
            "    AND inv.LANG_ID  = b.LANG_ID " +
            "    AND inv.WH_ID    = b.WH_ID " +
            "    AND inv.ITM_CODE = b.ITM_CODE " +
            "    AND inv.MFR_NAME = b.MFR_PART " +
            "WHERE " +
            "    b.IS_DELETED    = 0 " +
            "    AND b.C_ID      = :companyCodeId " +
            "    AND b.PLANT_ID  = :plantId " +
            "    AND b.LANG_ID   = :languageId " +
            "    AND b.WH_ID     = :warehouseId " +
            "    AND (:itemCode         IS NULL OR b.ITM_CODE  = :itemCode) " +
            "    AND (:itemText         IS NULL OR b.TEXT      = :itemText) " +
            "    AND (:manufacturerName IS NULL OR b.MFR_PART  = :manufacturerName)",
            nativeQuery = true)
    void insertStockReport(
            @Param("companyCodeId")    String companyCodeId,
            @Param("plantId")          String plantId,
            @Param("languageId")       String languageId,
            @Param("warehouseId")      String warehouseId,
            @Param("itemCode")         String itemCode,
            @Param("manufacturerName") String manufacturerName,
            @Param("itemText")         String itemText,
            @Param("binClassId")       Integer binClassId
    );
}