package com.tekclover.wms.core.controller.chatbot;


import lombok.Data;

@Data
public class QueryIntent {

    private String operation;   // COUNT, SUM
    private String entity;      // INBOUND, PUTAWAY, GR
    private String dateFilter;  // TODAY, YESTERDAY
    private String status;      // PENDING, COMPLETED
    private String itemCode;
    // getters setters
}