package com.tekclover.wms.api.enterprise.transaction.repository;

import com.tekclover.wms.api.enterprise.transaction.model.outbound.v2.PickListHeader;
import com.tekclover.wms.api.enterprise.transaction.repository.fragments.StreamableJpaSpecificationRepository;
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
public interface PickListHeaderRepository extends JpaRepository<PickListHeader, Long>,
        JpaSpecificationExecutor<PickListHeader>,
        StreamableJpaSpecificationRepository<PickListHeader> {

//    @Transactional
//    @Procedure(procedureName = "pick_list_cnf_update_proc")
//    public void updatePickupLineQualityHeaderLineCnfByUpdateProc(
//            @Param("companyCodeId") String companyCodeId,
//            @Param("plantId") String plantId,
//            @Param("languageId") String languageId,
//            @Param("warehouseId") String warehouseId,
//            @Param("oldRefDocNumber") String oldRefDocNumber,
//            @Param("oldPreOutboundNo") String oldPreOutboundNo,
//            @Param("newRefDocNumber") String newRefDocNumber,
//            @Param("newPreOutboundNo") String newPreOutboundNo,
//            @Param("salesOrderNo") String salesOrderNo);

    @Modifying
    @Transactional
    @Query(value =

            // PICKUP LINE
            "UPDATE PL SET " +
                    " PL.PICK_UTD_BY = OLD.PICK_UTD_BY, " +
                    " PL.PICK_CNF_BY = OLD.PICK_CNF_BY " +
                    "FROM tblpickupline PL " +
                    "JOIN tblpickupline OLD ON " +
                    " PL.C_ID = OLD.C_ID " +
                    " AND PL.PLANT_ID = OLD.PLANT_ID " +
                    " AND PL.LANG_ID = OLD.LANG_ID " +
                    " AND PL.WH_ID = OLD.WH_ID " +
                    " AND PL.SALES_ORDER_NUMBER = OLD.SALES_ORDER_NUMBER " +
                    " AND PL.ITM_CODE = OLD.ITM_CODE " +
                    " AND PL.MFR_NAME = OLD.MFR_NAME " +
                    " AND PL.OB_ORD_TYP_ID = OLD.OB_ORD_TYP_ID " +
                    "WHERE PL.IS_DELETED = 0 " +
                    " AND OLD.C_ID = :companyCodeId " +
                    " AND OLD.PLANT_ID = :plantId " +
                    " AND OLD.LANG_ID = :languageId " +
                    " AND OLD.WH_ID = :warehouseId " +
                    " AND OLD.REF_DOC_NO = :oldRefDocNumber " +
                    " AND OLD.PRE_OB_NO = :oldPreOutboundNo " +
                    " AND OLD.SALES_ORDER_NUMBER = :salesOrderNo " +
                    " AND PL.REF_DOC_NO = :newRefDocNumber " +
                    " AND PL.PRE_OB_NO = :newPreOutboundNo; " +

                    // QUALITY HEADER
                    "UPDATE QH SET " +
                    " QH.QC_CTD_BY = OLD.QC_CTD_BY, " +
                    " QH.QC_CNF_BY = OLD.QC_CNF_BY, " +
                    " QH.QC_UTD_BY = OLD.QC_UTD_BY " +
                    "FROM tblqualityheader QH " +
                    "JOIN tblqualityheader OLD ON " +
                    " QH.C_ID = OLD.C_ID " +
                    " AND QH.PLANT_ID = OLD.PLANT_ID " +
                    " AND QH.LANG_ID = OLD.LANG_ID " +
                    " AND QH.WH_ID = OLD.WH_ID " +
                    " AND QH.SALES_ORDER_NUMBER = OLD.SALES_ORDER_NUMBER " +
                    " AND QH.REF_FIELD_4 = OLD.REF_FIELD_4 " +
                    " AND QH.MFR_NAME = OLD.MFR_NAME " +
                    " AND QH.OB_ORD_TYP_ID = OLD.OB_ORD_TYP_ID " +
                    "WHERE QH.IS_DELETED = 0 " +
                    " AND OLD.C_ID = :companyCodeId " +
                    " AND OLD.PLANT_ID = :plantId " +
                    " AND OLD.LANG_ID = :languageId " +
                    " AND OLD.WH_ID = :warehouseId " +
                    " AND OLD.REF_DOC_NO = :oldRefDocNumber " +
                    " AND OLD.PRE_OB_NO = :oldPreOutboundNo " +
                    " AND OLD.SALES_ORDER_NUMBER = :salesOrderNo " +
                    " AND QH.REF_DOC_NO = :newRefDocNumber " +
                    " AND QH.PRE_OB_NO = :newPreOutboundNo; " +

                    // QUALITY LINE
                    "UPDATE QL SET " +
                    " QL.QC_CTD_BY = OLD.QC_CTD_BY, " +
                    " QL.QC_CNF_BY = OLD.QC_CNF_BY, " +
                    " QL.QC_UTD_BY = OLD.QC_UTD_BY " +
                    "FROM tblqualityline QL " +
                    "JOIN tblqualityline OLD ON " +
                    " QL.C_ID = OLD.C_ID " +
                    " AND QL.PLANT_ID = OLD.PLANT_ID " +
                    " AND QL.LANG_ID = OLD.LANG_ID " +
                    " AND QL.WH_ID = OLD.WH_ID " +
                    " AND QL.SALES_ORDER_NUMBER = OLD.SALES_ORDER_NUMBER " +
                    " AND QL.ITM_CODE = OLD.ITM_CODE " +
                    " AND QL.MANUFACTURER_NAME = OLD.MANUFACTURER_NAME " +
                    " AND QL.OB_ORD_TYP_ID = OLD.OB_ORD_TYP_ID " +
                    "WHERE QL.IS_DELETED = 0 " +
                    " AND OLD.C_ID = :companyCodeId " +
                    " AND OLD.PLANT_ID = :plantId " +
                    " AND OLD.LANG_ID = :languageId " +
                    " AND OLD.WH_ID = :warehouseId " +
                    " AND OLD.REF_DOC_NO = :oldRefDocNumber " +
                    " AND OLD.PRE_OB_NO = :oldPreOutboundNo " +
                    " AND OLD.SALES_ORDER_NUMBER = :salesOrderNo " +
                    " AND QL.REF_DOC_NO = :newRefDocNumber " +
                    " AND QL.PRE_OB_NO = :newPreOutboundNo",

            nativeQuery = true)
    void updatePickupLineQualityHeaderLineCnfByUpdateProcNative(
            String companyCodeId,
            String plantId,
            String languageId,
            String warehouseId,
            String oldRefDocNumber,
            String oldPreOutboundNo,
            String newRefDocNumber,
            String newPreOutboundNo,
            String salesOrderNo);

    @Transactional
    @Procedure(procedureName = "pick_list_delete_proc")
    void updateDeletionIndicatorPickListCancellationProc(@Param("companyCodeId") String companyCodeId,
                                                         @Param("plantId") String plantId,
                                                         @Param("languageId") String languageId,
                                                         @Param("warehouseId") String warehouseId,
                                                         @Param("refDocNumber") String refDocNumber,
                                                         @Param("preOutboundNo") String preOutboundNo,
                                                         @Param("updatedBy") String updatedBy,
                                                         @Param("updatedOn") Date updatedOn);


    @Modifying
    @Query(value =
            "UPDATE tblpreoutboundline SET IS_DELETED = 1, PRE_OB_UTD_BY = :updatedBy, PRE_OB_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deletePreOutboundLine(@Param("companyCodeId") String companyCodeId,
                              @Param("plantId") String plantId,
                              @Param("languageId") String languageId,
                              @Param("warehouseId") String warehouseId,
                              @Param("refDocNumber") String refDocNumber,
                              @Param("preOutboundNo") String preOutboundNo,
                              @Param("updatedBy") String updatedBy,
                              @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblpreoutboundheader SET IS_DELETED = 1, PRE_OB_UTD_BY = :updatedBy, PRE_OB_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deletePreOutboundHeader(@Param("companyCodeId") String companyCodeId,
                                @Param("plantId") String plantId,
                                @Param("languageId") String languageId,
                                @Param("warehouseId") String warehouseId,
                                @Param("refDocNumber") String refDocNumber,
                                @Param("preOutboundNo") String preOutboundNo,
                                @Param("updatedBy") String updatedBy,
                                @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblordermangementline SET IS_DELETED = 1, PICK_UP_UTD_BY = :updatedBy, PICK_UP_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteOrderManagementLine(@Param("companyCodeId") String companyCodeId,
                                  @Param("plantId") String plantId,
                                  @Param("languageId") String languageId,
                                  @Param("warehouseId") String warehouseId,
                                  @Param("refDocNumber") String refDocNumber,
                                  @Param("preOutboundNo") String preOutboundNo,
                                  @Param("updatedBy") String updatedBy,
                                  @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblordermangementheader SET IS_DELETED = 1, PICK_UP_UTD_BY = :updatedBy, PICK_UP_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteOrderManagementHeader(@Param("companyCodeId") String companyCodeId,
                                    @Param("plantId") String plantId,
                                    @Param("languageId") String languageId,
                                    @Param("warehouseId") String warehouseId,
                                    @Param("refDocNumber") String refDocNumber,
                                    @Param("preOutboundNo") String preOutboundNo,
                                    @Param("updatedBy") String updatedBy,
                                    @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tbloutboundlinedup SET IS_DELETED = 1, DLV_UTD_BY = :updatedBy, DLV_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteOutboundLineDup(@Param("companyCodeId") String companyCodeId,
                              @Param("plantId") String plantId,
                              @Param("languageId") String languageId,
                              @Param("warehouseId") String warehouseId,
                              @Param("refDocNumber") String refDocNumber,
                              @Param("preOutboundNo") String preOutboundNo,
                              @Param("updatedBy") String updatedBy,
                              @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tbloutboundline SET IS_DELETED = 1, DLV_UTD_BY = :updatedBy, DLV_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteOutboundLine(@Param("companyCodeId") String companyCodeId,
                           @Param("plantId") String plantId,
                           @Param("languageId") String languageId,
                           @Param("warehouseId") String warehouseId,
                           @Param("refDocNumber") String refDocNumber,
                           @Param("preOutboundNo") String preOutboundNo,
                           @Param("updatedBy") String updatedBy,
                           @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tbloutboundheader SET IS_DELETED = 1, DLV_UTD_BY = :updatedBy, DLV_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteOutboundHeader(@Param("companyCodeId") String companyCodeId,
                             @Param("plantId") String plantId,
                             @Param("languageId") String languageId,
                             @Param("warehouseId") String warehouseId,
                             @Param("refDocNumber") String refDocNumber,
                             @Param("preOutboundNo") String preOutboundNo,
                             @Param("updatedBy") String updatedBy,
                             @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblpickupline SET IS_DELETED = 1, PICK_UTD_BY = :updatedBy, PICK_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deletePickupLine(@Param("companyCodeId") String companyCodeId,
                         @Param("plantId") String plantId,
                         @Param("languageId") String languageId,
                         @Param("warehouseId") String warehouseId,
                         @Param("refDocNumber") String refDocNumber,
                         @Param("preOutboundNo") String preOutboundNo,
                         @Param("updatedBy") String updatedBy,
                         @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblpickupheader SET IS_DELETED = 1, PICK_UTD_BY = :updatedBy, PICK_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deletePickupHeader(@Param("companyCodeId") String companyCodeId,
                           @Param("plantId") String plantId,
                           @Param("languageId") String languageId,
                           @Param("warehouseId") String warehouseId,
                           @Param("refDocNumber") String refDocNumber,
                           @Param("preOutboundNo") String preOutboundNo,
                           @Param("updatedBy") String updatedBy,
                           @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblqualityline SET IS_DELETED = 1, QC_UTD_BY = :updatedBy, QC_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteQualityLine(@Param("companyCodeId") String companyCodeId,
                          @Param("plantId") String plantId,
                          @Param("languageId") String languageId,
                          @Param("warehouseId") String warehouseId,
                          @Param("refDocNumber") String refDocNumber,
                          @Param("preOutboundNo") String preOutboundNo,
                          @Param("updatedBy") String updatedBy,
                          @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblqualityheader SET IS_DELETED = 1, QC_UTD_BY = :updatedBy, QC_UTD_ON = :updatedOn " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND PRE_OB_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteQualityHeader(@Param("companyCodeId") String companyCodeId,
                            @Param("plantId") String plantId,
                            @Param("languageId") String languageId,
                            @Param("warehouseId") String warehouseId,
                            @Param("refDocNumber") String refDocNumber,
                            @Param("preOutboundNo") String preOutboundNo,
                            @Param("updatedBy") String updatedBy,
                            @Param("updatedOn") Date updatedOn);

    @Modifying
    @Query(value =
            "UPDATE tblinventorymovement SET IS_DELETED = 1 " +
                    "WHERE C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
                    "AND REF_DOC_NO = :refDocNumber AND REF_NO = :preOutboundNo AND IS_DELETED = 0",
            nativeQuery = true)
    int deleteInventoryMovement(@Param("companyCodeId") String companyCodeId,
                                @Param("plantId") String plantId,
                                @Param("languageId") String languageId,
                                @Param("warehouseId") String warehouseId,
                                @Param("refDocNumber") String refDocNumber,
                                @Param("preOutboundNo") String preOutboundNo);

}