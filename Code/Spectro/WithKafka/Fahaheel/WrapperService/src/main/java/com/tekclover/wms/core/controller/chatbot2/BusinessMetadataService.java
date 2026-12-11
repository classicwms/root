package com.tekclover.wms.core.controller.chatbot2;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class BusinessMetadataService {

    public String getPrompt() {
        return 
                "Business Metadata:\n" +
                "Table: tbliborder2\n" +
                "- Purpose: Inbound Orders\n" +
                "- Primary Key: order_id\n" +
                "- Created Date: order_received_on\n" +
                "- Updated Date: order_received_on\n" +
//                "- Delay Status: ref_field_4\n\n" +

                "Table: tblgrline\n" +
                "- Purpose: Goods Receipt\n" +
                "- Created Date: gr_ctd_on\n\n" +

                "Table: tblputawayline\n" +
                "- Purpose: Putaway Confirmation\n" +
                "- Created Date: ctd_on\n\n" +

                "Rules:\n" +
                "- Today means ctd_on\n" +
                "- Never use OrderDate\n" +
                "- Never use order_received_on\n" +
                "- Never invent columns\n" +
                "- Use only the listed columns\n" +
                "- Return SQL only\n" +
                "- No markdown\n" +
                "- If question is unclear return UNKNOWN\n";
    }
}