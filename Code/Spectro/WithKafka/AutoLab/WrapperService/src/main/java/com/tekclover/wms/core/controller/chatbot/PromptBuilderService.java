//package com.tekclover.wms.core.controller.chatbot;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import java.util.List;
//
//@Service
//public class PromptBuilderService {
//
//    @Autowired
//    private IntentService intentService;
//
//    @Autowired
//    private SchemaService schemaService;
//
//    public String buildPrompt(String question) {
//
//        StringBuilder sb = new StringBuilder();
//
//        sb.append("You are an expert Microsoft SQL Server developer.\n\n");
//
//        sb.append("Database: WMS_ALMPROD\n\n");
//
//        sb.append("Rules:\n");
//        sb.append("1. Return ONLY SQL Server SELECT query.\n");
//        sb.append("2. Never use INSERT, UPDATE, DELETE, DROP, ALTER.\n");
//        sb.append("3. Return only SQL.\n");
//        sb.append("4. Do not explain.\n\n");
//
//        List<String> tables = intentService.findTables(question);
//
//        for(String table : tables){
//
//            sb.append("Table : ").append(table).append("\n");
//
//            List<ColumnInfo> columns = schemaService.getColumns(table);
//
//            sb.append("Columns:\n");
//
//            if(columns != null){
//
//                for(ColumnInfo c : columns){
//
//                    sb.append("- ").append(c.getColumnName()).append("\n");
//
//                }
//            }
//
//            sb.append("\n");
//        }
//
//        sb.append("Business Rules:\n");
//        sb.append("- ctd_on = Created Date\n");
//        sb.append("- utd_on = Updated Date\n");
//        sb.append("- Use only listed columns.\n\n");
//
//        sb.append("Question:\n");
//        sb.append(question);
//
//        return sb.toString();
//    }
//}