package com.tekclover.wms.core.controller.chatbot;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class IntentService {

    public QueryIntent parse(String question){

        question = question.toLowerCase();

        QueryIntent intent = new QueryIntent();

        if(question.contains("count") || question.contains("how many")){
            intent.setOperation("COUNT");
        }

        if(question.contains("reports") || question.contains("report")) {
            intent.setOperation("REPORTS");
        }

        if(question.contains("inbound")){
            intent.setEntity("INBOUND");
        }
        if(question.contains("outbound")){
            intent.setEntity("OUTBOUND");
        }

        if(question.contains("putaway")){
            intent.setEntity("PUTAWAY");
        }

        if (question.contains("inventory")) {
            intent.setEntity("INVENTORY");
        }

        if (question.contains("report")) {
            intent.setOperation("REPORT");
        }

        if(question.contains("gr")){
            intent.setEntity("GR");
        }

        if(question.contains("today")){
            intent.setDateFilter("TODAY");
        }
        if(question.contains("yesterday")){
            intent.setDateFilter("YESTERDAY");
        }

        if(question.contains("pending")){
            intent.setStatus("PENDING");
        }

        if(question.contains("completed")){
            intent.setStatus("COMPLETED");
        }

        if(question.contains("failed") || question.contains("fail")){
            intent.setStatus("FAILED");
        }

        if(question.contains("item") || question.contains("item code")){
            intent.setItemCode("ITEM_CODE");
        }


        return intent;
    }
}