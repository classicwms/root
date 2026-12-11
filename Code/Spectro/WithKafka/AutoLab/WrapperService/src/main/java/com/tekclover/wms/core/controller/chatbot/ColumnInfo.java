package com.tekclover.wms.core.controller.chatbot;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ColumnInfo {

    private String tableName;
    private String columnName;
    private String dataType;
}