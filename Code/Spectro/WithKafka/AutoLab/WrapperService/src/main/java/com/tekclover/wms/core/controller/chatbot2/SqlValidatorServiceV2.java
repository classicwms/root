package com.tekclover.wms.core.controller.chatbot2;

import com.tekclover.wms.core.controller.chatbot.SchemaService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SqlValidatorServiceV2 {

    @Autowired
    private SchemaService schemaService;

    public String validateAndClean(String sql) {

        sql = sql.replace("```sql", "")
                 .replace("```", "")
                 .trim();

//        if ("UNKNOWN".equalsIgnoreCase(sql)) {
//            throw new RuntimeException("AI could not understand the question.");
//        }

        if (!sql.toUpperCase().startsWith("SELECT")) {
            throw new RuntimeException("Only SELECT queries are allowed.");
        }

        String upper = sql.toUpperCase();

        if (upper.contains("DROP ") ||
            upper.contains("DELETE ") ||
            upper.contains("UPDATE ") ||
            upper.contains("INSERT ") ||
            upper.contains("ALTER ") ||
            upper.contains("TRUNCATE ")) {
            throw new RuntimeException("Dangerous SQL detected.");
        }

        return sql;
    }
}