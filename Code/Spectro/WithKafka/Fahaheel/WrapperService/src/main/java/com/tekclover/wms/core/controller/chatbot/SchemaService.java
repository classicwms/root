package com.tekclover.wms.core.controller.chatbot;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SchemaService {

    private final JdbcTemplate jdbcTemplate;

    public SchemaService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private Map<String, List<ColumnInfo>> schemaMap = new HashMap<>();

    @PostConstruct
    public void loadSchema() {

        String sql =
                "SELECT TABLE_NAME,COLUMN_NAME,DATA_TYPE " +
                "FROM INFORMATION_SCHEMA.COLUMNS " +
                "ORDER BY TABLE_NAME,ORDINAL_POSITION";

        List<Map<String,Object>> rows = jdbcTemplate.queryForList(sql);

        for(Map<String,Object> row : rows){

            String table = row.get("TABLE_NAME").toString();

            ColumnInfo column = new ColumnInfo(
                    table,
                    row.get("COLUMN_NAME").toString(),
                    row.get("DATA_TYPE").toString());

            schemaMap
                    .computeIfAbsent(table,k->new ArrayList<>())
                    .add(column);
        }

        System.out.println("Loaded Tables : " + schemaMap.size());
    }

    public List<ColumnInfo> getColumns(String table){

        return schemaMap.get(table);
    }
}