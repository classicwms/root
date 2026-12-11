package com.tekclover.wms.api.transaction.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.tekclover.wms.api.transaction.model.inbound.v2.InboundHeaderV2;
import com.tekclover.wms.api.transaction.repository.fragments.StreamableJpaSpecificationRepository;

@Repository
@Transactional
public interface InboundHeaderV2Repository extends JpaRepository<InboundHeaderV2, Long>,
        JpaSpecificationExecutor<InboundHeaderV2>, StreamableJpaSpecificationRepository<InboundHeaderV2> {

    Optional<InboundHeaderV2> findByWarehouseIdAndRefDocNumberAndPreInboundNoAndDeletionIndicator(
            String warehouseId, String refDocNumber, String preInboundNo, Long deletionIndicator);

    List<InboundHeaderV2> findByRefDocNumberAndDeletionIndicator(String refDocNumber, Long deletionIndicator);

    Optional<InboundHeaderV2> findByLanguageIdAndCompanyCodeAndPlantIdAndWarehouseIdAndRefDocNumberAndPreInboundNoAndDeletionIndicator(
            String languageId, String companyCodeId, String plantId,
            String warehouseId, String refDocNumber, String preInboundNo, Long deletionIndicator);

    @Query(value = "Select \r\n" +
            "CASE \r\n" +
            "When OrderLinesCount IS NOT NULL THEN OrderLinesCount \r\n" +
            "Else 0 \r\n" +
            "END as countOfOrderLines \r\n" +
            "From \r\n" +
            "(Select COUNT(*) as OrderLinesCount \r\n" +
            "From tblinboundline \r\n" +
            "Where ref_doc_no IN (:refDocNumber) AND is_deleted = 0 \r\n" +
            ") As CountsSubquery ", nativeQuery = true)
    Long getCountOfTheOrderLinesByRefDocNumber(@Param(value = "refDocNumber") String refDocNumber);

    @Query(value = "Select \r\n" +
            "CASE \r\n" +
            "When OrderLinesCount IS NOT NULL THEN OrderLinesCount \r\n" +
            "Else 0 \r\n" +
            "END as countOfOrderLines \r\n" +
            "From \r\n" +
            "(Select COUNT(*) as OrderLinesCount \r\n" +
            "From tblinboundline \r\n" +
            "Where ref_doc_no IN (:refDocNumber) AND is_deleted = 0 AND \r\n" +
            "PRE_IB_NO IN (:preInboundNo) AND C_ID = :companyCode AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId \r\n" +
            ") As CountsSubquery ", nativeQuery = true)
    Long getCountOfTheOrderLinesByRefDocNumber(@Param("refDocNumber") String refDocNumber,
                                               @Param("companyCode") String companyCode,
                                               @Param("preInboundNo") String preInboundNo,
                                               @Param("plantId") String plantId,
                                               @Param("languageId") String languageId,
                                               @Param("warehouseId") String warehouseId);

    @Query(value = "Select \r\n" +
            "CASE \r\n" +
            "When SUM(il.accept_qty + il.damage_qty) > 0 Then \r\n" +
            "(Select COUNT(*) \r\n" +
            "From tblinboundline \r\n" +
            "Where ref_doc_no IN (:refDocNumber) And is_deleted = 0 AND STATUS_ID = 20) \r\n" +
            "Else 0 \r\n" +
            "END as receivedLines \r\n" +
            "From tblinboundline il ", nativeQuery = true)
    Long getReceivedLinesByRefDocNumberOld(@Param(value = "refDocNumber") String refDocNumber);

    @Query(value =
            "Select COUNT(*) \r\n" +
            "From tblputawayline \r\n" +
            "Where ref_doc_no IN (:refDocNumber) And is_deleted = 0 AND STATUS_ID IN (20,24) \r\n"
           , nativeQuery = true)
    Long getReceivedLinesByRefDocNumber(@Param(value = "refDocNumber") String refDocNumber);

    @Query(value =
            "Select COUNT(*) \r\n" +
            "From tblputawayline \r\n" +
            "Where ref_doc_no IN (:refDocNumber) And is_deleted = 0 AND STATUS_ID IN (20,24) AND\r\n"+
            "PRE_IB_NO IN (:preInboundNo) AND C_ID = :companyCode AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId \r\n"
           , nativeQuery = true)
    Long getReceivedLinesByRefDocNumber(@Param("refDocNumber") String refDocNumber,
                                        @Param("companyCode") String companyCode,
                                        @Param("preInboundNo") String preInboundNo,
                                        @Param("plantId") String plantId,
                                        @Param("languageId") String languageId,
                                        @Param("warehouseId") String warehouseId);

    InboundHeaderV2 findByCompanyCodeAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndDeletionIndicator(
            String companyCode, String plantId, String languageId, String warehouseId, String refDocNumber, Long deletionIndicator);

    InboundHeaderV2 findByCompanyCodeAndPlantIdAndLanguageIdAndWarehouseIdAndRefDocNumberAndPreInboundNoAndDeletionIndicator(
            String companyCode, String plantId, String languageId, String warehouseId, String refDocNumber, String preInboundNo, Long deletionIndicator);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE InboundHeaderV2 ib SET ib.statusId = :statusId, ib.confirmedBy = :confirmedBy, ib.confirmedOn = :confirmedOn, ib.statusDescription = :statusDescription \n" +
            "WHERE ib.warehouseId = :warehouseId AND ib.refDocNumber = :refDocNumber and ib.companyCode = :companyCode and ib.plantId = :plantId and ib.languageId = :languageId")
    void updateInboundHeaderStatus(@Param("warehouseId") String warehouseId,
                                   @Param("companyCode") String companyCode,
                                   @Param("plantId") String plantId,
                                   @Param("languageId") String languageId,
                                   @Param("refDocNumber") String refDocNumber,
                                   @Param("statusId") Long statusId,
                                   @Param("statusDescription") String statusDescription,
                                   @Param("confirmedBy") String confirmedBy,
                                   @Param("confirmedOn") Date confirmedOn);
    
    //----------------------------Added-by-Muru--------------------------------------------------------------
    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE tblinboundheader\r\n"
    		+ "	SET STATUS_ID = :statusId, STATUS_TEXT = :statusDescription, \r\n"
    		+ "	UTD_BY = :updatedBy, utd_on = :updatedOn, IB_CNF_BY = :updatedBy, IB_CNF_ON = :updatedOn\r\n"
    		+ "	WHERE IS_DELETED = 0 AND \r\n"
    		+ "			C_ID = :companyCodeId AND PLANT_ID = :plantId AND LANG_ID = :languageId AND WH_ID = :warehouseId AND \r\n"
    		+ "			REF_DOC_NO = :refDocNumber AND PRE_IB_NO = :preInboundNo", nativeQuery = true)
    void updateInboundHeaderStatusOnPartialConfirmation(
    		@Param("companyCodeId") String companyCode,
            @Param("plantId") String plantId,
            @Param("languageId") String languageId,
            @Param("warehouseId") String warehouseId,
            @Param("refDocNumber") String refDocNumber,
            @Param("preInboundNo") String preInboundNo,
            @Param("statusId") Long statusId,
            @Param("statusDescription") String statusDescription,
            @Param("updatedBy") String updatedBy,
            @Param("updatedOn") Date updatedOn);

    //-------------------------------------------------------------------------------------------------------

//    @Transactional
//    @Procedure(procedureName = "header_status_update_ib_cnf_proc")
//    void updateHeaderStatusInboundConfirmProcedure(
//            @Param("companyCodeId") String companyCode,
//            @Param("plantId") String plantId,
//            @Param("languageId") String languageId,
//            @Param("warehouseId") String warehouseId,
//            @Param("refDocNumber") String refDocNumber,
//            @Param("preInboundNo") String preInboundNo,
//            @Param("statusId") Long statusId,
//            @Param("statusDescription") String statusDescription,
//            @Param("updatedBy") String updatedBy,
//            @Param("updatedOn") Date updatedOn);

    // Update 1: tblpreinboundheader
    @Modifying
    @Transactional
    @Query(value = "UPDATE tblpreinboundheader " +
            "SET STATUS_ID = :statusId, " +
            "    STATUS_TEXT = :statusDescription, " +
            "    UTD_BY = :updatedBy, " +
            "    UTD_ON = :updatedOn " +
            "WHERE IS_DELETED = 0 " +
            "AND C_ID = :companyCodeId " +
            "AND PLANT_ID = :plantId " +
            "AND LANG_ID = :languageId " +
            "AND WH_ID = :warehouseId " +
            "AND REF_DOC_NO = :refDocNumber " +
            "AND PRE_IB_NO = :preInboundNo",
            nativeQuery = true)
    void updatePreInboundHeaderStatusIbCnf(
            @Param("companyCodeId")     String companyCodeId,
            @Param("plantId")           String plantId,
            @Param("languageId")        String languageId,
            @Param("warehouseId")       String warehouseId,
            @Param("refDocNumber")      String refDocNumber,
            @Param("preInboundNo")      String preInboundNo,
            @Param("statusId")          Long statusId,
            @Param("statusDescription") String statusDescription,
            @Param("updatedBy")         String updatedBy,
            @Param("updatedOn")         Date updatedOn
    );

    // Update 2: tblinboundheader
    @Modifying
    @Transactional
    @Query(value = "UPDATE tblinboundheader " +
            "SET STATUS_ID = :statusId, " +
            "    STATUS_TEXT = :statusDescription, " +
            "    UTD_BY = :updatedBy, " +
            "    UTD_ON = :updatedOn, " +
            "    IB_CNF_BY = :updatedBy, " +
            "    IB_CNF_ON = :updatedOn " +
            "WHERE IS_DELETED = 0 " +
            "AND C_ID = :companyCodeId " +
            "AND PLANT_ID = :plantId " +
            "AND LANG_ID = :languageId " +
            "AND WH_ID = :warehouseId " +
            "AND REF_DOC_NO = :refDocNumber " +
            "AND PRE_IB_NO = :preInboundNo",
            nativeQuery = true)
    void updateInboundHeaderStatusIbCnf(
            @Param("companyCodeId")     String companyCodeId,
            @Param("plantId")           String plantId,
            @Param("languageId")        String languageId,
            @Param("warehouseId")       String warehouseId,
            @Param("refDocNumber")      String refDocNumber,
            @Param("preInboundNo")      String preInboundNo,
            @Param("statusId")          Long statusId,
            @Param("statusDescription") String statusDescription,
            @Param("updatedBy")         String updatedBy,
            @Param("updatedOn")         Date updatedOn
    );

    // Update 3: tblgrheader
    @Modifying
    @Transactional
    @Query(value = "UPDATE tblgrheader " +
            "SET STATUS_ID = :statusId, " +
            "    STATUS_TEXT = :statusDescription, " +
            "    GR_CNF_BY = :updatedBy, " +
            "    GR_CNF_ON = :updatedOn " +
            "WHERE IS_DELETED = 0 " +
            "AND C_ID = :companyCodeId " +
            "AND PLANT_ID = :plantId " +
            "AND LANG_ID = :languageId " +
            "AND WH_ID = :warehouseId " +
            "AND REF_DOC_NO = :refDocNumber " +
            "AND PRE_IB_NO = :preInboundNo",
            nativeQuery = true)
    void updateGrHeaderStatusIbCnf(
            @Param("companyCodeId")     String companyCodeId,
            @Param("plantId")           String plantId,
            @Param("languageId")        String languageId,
            @Param("warehouseId")       String warehouseId,
            @Param("refDocNumber")      String refDocNumber,
            @Param("preInboundNo")      String preInboundNo,
            @Param("statusId")          Long statusId,
            @Param("statusDescription") String statusDescription,
            @Param("updatedBy")         String updatedBy,
            @Param("updatedOn")         Date updatedOn
    );

    // Update 4: tblstagingheader
    @Modifying
    @Transactional
    @Query(value = "UPDATE tblstagingheader " +
            "SET STATUS_ID = :statusId, " +
            "    STATUS_TEXT = :statusDescription, " +
            "    ST_CNF_BY = :updatedBy, " +
            "    ST_CNF_ON = :updatedOn " +
            "WHERE IS_DELETED = 0 " +
            "AND C_ID = :companyCodeId " +
            "AND PLANT_ID = :plantId " +
            "AND LANG_ID = :languageId " +
            "AND WH_ID = :warehouseId " +
            "AND REF_DOC_NO = :refDocNumber " +
            "AND PRE_IB_NO = :preInboundNo",
            nativeQuery = true)
    void updateStagingHeaderStatusIbCnf(
            @Param("companyCodeId")     String companyCodeId,
            @Param("plantId")           String plantId,
            @Param("languageId")        String languageId,
            @Param("warehouseId")       String warehouseId,
            @Param("refDocNumber")      String refDocNumber,
            @Param("preInboundNo")      String preInboundNo,
            @Param("statusId")          Long statusId,
            @Param("statusDescription") String statusDescription,
            @Param("updatedBy")         String updatedBy,
            @Param("updatedOn")         Date updatedOn
    );


//    @Transactional
//    @Procedure(procedureName = "[pah_grl_stgl_pibl_status_update_ib_cnf_proc]")
//    void updatePahGrlStglPiblStatusInboundConfirmProcedure(
//            @Param("companyCodeId") String companyCode,
//            @Param("plantId") String plantId,
//            @Param("languageId") String languageId,
//            @Param("warehouseId") String warehouseId,
//            @Param("refDocNumber") String refDocNumber,
//            @Param("preInboundNo") String preInboundNo,
//            @Param("statusId") Long statusId,
//            @Param("statusId2") Long statusId2,
//            @Param("statusDescription") String statusDescription,
//            @Param("statusDescription2") String statusDescription2,
//            @Param("updatedBy") String updatedBy,
//            @Param("updatedOn") Date updatedOn);

    @Modifying
    @Transactional
    @Query(value =
            "WITH X AS ( " +
                    "   SELECT C_ID, PLANT_ID, LANG_ID, WH_ID, REF_DOC_NO, PRE_IB_NO, IB_LINE_NO, ITM_CODE, MFR_NAME " +
                    "   FROM tblinboundline " +
                    "   WHERE IS_DELETED = 0 " +
                    "     AND REF_FIELD_2 = 'TRUE' " +
                    "     AND STATUS_ID = :statusId " +
                    "     AND C_ID = :companyCode " +
                    "     AND PLANT_ID = :plantId " +
                    "     AND LANG_ID = :languageId " +
                    "     AND WH_ID = :warehouseId " +
                    "     AND REF_DOC_NO = :refDocNumber " +
                    "     AND PRE_IB_NO = :preInboundNo " +
                    ") " +

                    // PAH
                    "UPDATE PAH SET " +
                    "   PAH.STATUS_ID = :statusId, " +
                    "   PAH.STATUS_TEXT = :statusDescription, " +
                    "   PAH.PA_CNF_BY = :updatedBy, " +
                    "   PAH.PA_CNF_ON = :updatedOn " +
                    "FROM tblputawayheader PAH " +
                    "INNER JOIN X ON " +
                    "   PAH.C_ID = X.C_ID AND PAH.PLANT_ID = X.PLANT_ID AND PAH.LANG_ID = X.LANG_ID AND PAH.WH_ID = X.WH_ID " +
                    "   AND PAH.REF_DOC_NO = X.REF_DOC_NO AND PAH.PRE_IB_NO = X.PRE_IB_NO " +
                    "   AND PAH.REF_FIELD_5 = X.ITM_CODE AND PAH.MFR_NAME = X.MFR_NAME " +
                    "   AND PAH.REF_FIELD_9 = X.IB_LINE_NO " +
                    "   AND PAH.IS_DELETED = 0; " +

                    // PIBL
                    "UPDATE PIBL SET " +
                    "   PIBL.STATUS_ID = :statusId, " +
                    "   PIBL.STATUS_TEXT = :statusDescription, " +
                    "   PIBL.UTD_BY = :updatedBy, " +
                    "   PIBL.UTD_ON = :updatedOn " +
                    "FROM tblpreinboundline PIBL " +
                    "INNER JOIN X ON " +
                    "   PIBL.C_ID = X.C_ID AND PIBL.PLANT_ID = X.PLANT_ID AND PIBL.LANG_ID = X.LANG_ID AND PIBL.WH_ID = X.WH_ID " +
                    "   AND PIBL.REF_DOC_NO = X.REF_DOC_NO AND PIBL.PRE_IB_NO = X.PRE_IB_NO " +
                    "   AND PIBL.ITM_CODE = X.ITM_CODE AND PIBL.MFR_NAME = X.MFR_NAME " +
                    "   AND PIBL.IB_LINE_NO = X.IB_LINE_NO " +
                    "   AND PIBL.IS_DELETED = 0; " +

                    // GRL
                    "UPDATE GRL SET " +
                    "   GRL.STATUS_ID = :statusId, " +
                    "   GRL.STATUS_TEXT = :statusDescription, " +
                    "   GRL.GR_CNF_BY = :updatedBy, " +
                    "   GRL.GR_CNF_ON = :updatedOn " +
                    "FROM tblgrline GRL " +
                    "INNER JOIN X ON " +
                    "   GRL.C_ID = X.C_ID AND GRL.PLANT_ID = X.PLANT_ID AND GRL.LANG_ID = X.LANG_ID AND GRL.WH_ID = X.WH_ID " +
                    "   AND GRL.REF_DOC_NO = X.REF_DOC_NO AND GRL.PRE_IB_NO = X.PRE_IB_NO " +
                    "   AND GRL.ITM_CODE = X.ITM_CODE AND GRL.MFR_NAME = X.MFR_NAME " +
                    "   AND GRL.IB_LINE_NO = X.IB_LINE_NO " +
                    "   AND GRL.IS_DELETED = 0 " +
                    "   AND GRL.STATUS_ID <> :statusId; " +

                    // STGL (separate filter: STATUS_ID = 24)
                    "UPDATE STGL SET " +
                    "   STGL.STATUS_ID = :statusId2, " +
                    "   STGL.STATUS_TEXT = :statusDescription2, " +
                    "   STGL.ST_CNF_BY = :updatedBy, " +
                    "   STGL.ST_CNF_ON = :updatedOn " +
                    "FROM tblstagingline STGL " +
                    "INNER JOIN ( " +
                    "   SELECT C_ID, PLANT_ID, LANG_ID, WH_ID, REF_DOC_NO, PRE_IB_NO, IB_LINE_NO, ITM_CODE, MFR_NAME " +
                    "   FROM tblinboundline " +
                    "   WHERE IS_DELETED = 0 " +
                    "     AND REF_FIELD_2 = 'TRUE' " +
                    "     AND STATUS_ID = 24 " +
                    "     AND C_ID = :companyCode " +
                    "     AND PLANT_ID = :plantId " +
                    "     AND LANG_ID = :languageId " +
                    "     AND WH_ID = :warehouseId " +
                    "     AND REF_DOC_NO = :refDocNumber " +
                    "     AND PRE_IB_NO = :preInboundNo " +
                    ") X2 ON " +
                    "   STGL.C_ID = X2.C_ID AND STGL.PLANT_ID = X2.PLANT_ID AND STGL.LANG_ID = X2.LANG_ID AND STGL.WH_ID = X2.WH_ID " +
                    "   AND STGL.REF_DOC_NO = X2.REF_DOC_NO AND STGL.PRE_IB_NO = X2.PRE_IB_NO " +
                    "   AND STGL.ITM_CODE = X2.ITM_CODE AND STGL.MFR_NAME = X2.MFR_NAME " +
                    "   AND STGL.IB_LINE_NO = X2.IB_LINE_NO " +
                    "   AND STGL.IS_DELETED = 0",
            nativeQuery = true)
    void updatePahGrlStglPiblStatusInboundConfirmNative(
            @Param("companyCode") String companyCode,
            @Param("plantId") String plantId,
            @Param("languageId") String languageId,
            @Param("warehouseId") String warehouseId,
            @Param("refDocNumber") String refDocNumber,
            @Param("preInboundNo") String preInboundNo,
            @Param("statusId") Long statusId,
            @Param("statusId2") Long statusId2,
            @Param("statusDescription") String statusDescription,
            @Param("statusDescription2") String statusDescription2,
            @Param("updatedBy") String updatedBy,
            @Param("updatedOn") Date updatedOn
    );


    @Modifying
    @Query(value = "UPDATE tblinboundheader SET STATUS_ID = :statusId, STATUS_TEXT = :statusDescription, " +
            "UTD_BY = :updatedBy, UTD_ON = :updatedOn, IB_CNF_BY = :updatedBy, IB_CNF_ON = :updatedOn " +
            "WHERE IS_DELETED = 0 AND C_ID = :companyCodeId AND PLANT_ID = :plantId " +
            "AND LANG_ID = :languageId AND WH_ID = :warehouseId " +
            "AND REF_DOC_NO = :refDocNumber AND PRE_IB_NO = :preInboundNo " +
            "AND (select count(*) from tblinboundline where ref_doc_no = :refDocNumber and PRE_IB_NO = :preInboundNo) = " +
            "(select count(*) from tblinboundline where ref_doc_no = :refDocNumber and PRE_IB_NO = :preInboundNo and status_id = 24) ", nativeQuery = true)
    void updateInboundHeader(@Param("statusId") Long statusId, @Param("statusDescription") String statusDescription,
                             @Param("updatedBy") String updatedBy, @Param("updatedOn") Date updatedOn,
                             @Param("companyCodeId") String companyCodeId, @Param("plantId") String plantId,
                             @Param("languageId") String languageId, @Param("warehouseId") String warehouseId,
                             @Param("refDocNumber") String refDocNumber, @Param("preInboundNo") String preInboundNo);


}