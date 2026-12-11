package com.tekclover.wms.core.controller.chatbot;

import org.springframework.stereotype.Service;

@Service
public class SqlTemplateService {

    public String build(QueryIntent intent){

        if("COUNT".equals(intent.getOperation())
                && "INBOUND".equals(intent.getEntity())
                && "TODAY".equals(intent.getDateFilter())){

            return "SELECT COUNT(*) " +
                    "FROM tbliborder2 " +
                    "WHERE CAST(order_received_on AS DATE)=CAST(GETDATE() AS DATE)";
        }

        if("COUNT".equals(intent.getOperation())
                && "PUTAWAY".equals(intent.getEntity())){

            return "SELECT COUNT(*) FROM tblputawayline";
        }

        if("COUNT".equals(intent.getOperation())
                && "GR".equals(intent.getEntity())){

            return "SELECT COUNT(*) FROM tblgrline";
        }

        return null;
    }
}