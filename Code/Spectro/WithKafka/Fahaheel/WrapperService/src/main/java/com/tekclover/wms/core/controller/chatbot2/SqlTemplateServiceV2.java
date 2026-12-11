package com.tekclover.wms.core.controller.chatbot2;

import com.tekclover.wms.core.controller.chatbot.QueryIntent;
import org.springframework.stereotype.Service;

@Service
public class SqlTemplateServiceV2 {

    public String build(QueryIntent intent){

        if("COUNT".equals(intent.getOperation())
                && "INBOUND".equals(intent.getEntity())
                && "TODAY".equals(intent.getDateFilter())){

            return "SELECT COUNT(*) AS Today_InboundOrder_Count " +
                    "FROM tbliborder2 " +
                    "WHERE CAST(order_received_on AS DATE)=CAST(GETDATE() AS DATE)";
        }

        if("COUNT".equals(intent.getOperation()) && "FAILED".equals(intent.getStatus())
                && "INBOUND".equals(intent.getEntity())){

            return "SELECT COUNT(*) AS Failed_InboundOrder_Count " +
                    "FROM tbliborder2 where processed_status_id = 100" ;
        }


        if("COUNT".equals(intent.getOperation()) && "FAILED".equals(intent.getStatus())
                && "OUTBOUND".equals(intent.getEntity())){

            return "SELECT COUNT(*) AS Failed_OutboundOrder_Count " +
                    "FROM tbloborder2 where processed_status_id = 100" ;
        }


        if("COUNT".equals(intent.getOperation())
                && "INBOUND".equals(intent.getEntity())){

            return "SELECT COUNT(*) AS inbound_count " +
                    "FROM tbliborder2 " ;
        }

        if("COUNT".equals(intent.getOperation())
                && "OUTBOUND".equals(intent.getEntity())){

            return "SELECT COUNT(*) AS Total_OutboundOrder_Count " +
                    "FROM tbloborder2 " ;
        }


        if("COUNT".equals(intent.getOperation())
                && "GR".equals(intent.getEntity())
                && "TODAY".equals(intent.getDateFilter())){

            return "SELECT COUNT(*) AS gr_count " +
                    "FROM tblgrline " +
                    "WHERE CAST(gr_ctd_on AS DATE)=CAST(GETDATE() AS DATE)";
        }

        if("COUNT".equals(intent.getOperation())
                && "PUTAWAY".equals(intent.getEntity())
                && "TODAY".equals(intent.getDateFilter())){

            return "SELECT COUNT(*) AS putaway_count " +
                    "FROM tblputawayline " +
                    "WHERE CAST(ctd_on AS DATE)=CAST(GETDATE() AS DATE)";
        }

        if ("REPORT".equals(intent.getOperation())
                && "INVENTORY".equals(intent.getEntity()) && "ITEM_CODE".equals(intent.getItemCode())) {

            return " SELECT LANG_ID AS languageId, C_ID AS companyId, PLANT_ID AS plantId, WH_ID AS warehouseId, \n" +
                    " PAL_CODE AS palletCode, CASE_CODE AS CaseCode, PACK_BARCODE AS packBarCode, ITM_CODE AS itemCode, \n" +
                    " ST_BIN AS storageBim, BIN_CL_ID AS binClassId, TEXT AS itemText, INV_QTY AS inventoryQty, ALLOC_QTY AS allocatedQty, MFR_DATE AS manufacturerDate, EXP_DATE AS expiryDate, \n" +
                    " REF_FIELD_4 AS totalInventoryQty, IU_CTD_BY AS createdBy, IU_CTD_ON AS createdOn, BARCODE_ID AS barcodeId, MFR_NAME AS manufacturerName, \n" +
                    " C_TEXT AS companyDescription, PLANT_TEXT AS plantDescription, WH_TEXT AS warehouseDescription, STATUS_TEXT AS statusDescription FROM tblinventory \n" +
                    " WHERE ITM_CODE = "+ intent.getItemCode() +" IS_DELETED = 0 AND REF_FIELD_4 > 0 AND inv_id in (select max(inv_id) from tblinventory where is_deleted = 0 group by itm_code,mfr_name,st_bin,plant_id,wh_id,c_id,lang_id)";
        }

        return null;
    }
}