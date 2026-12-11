package com.tekclover.wms.core.controller.chatbot2;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AiQueryCacheRepositoryV2 {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String normalize(String q) {
        return q.toLowerCase()
                .replaceAll("[^a-z0-9 ]", "")
                .replaceAll("\\\\s+", " ")
                .trim();
    }

    public String findSql(String question) {

        try {
            return jdbcTemplate.queryForObject(
                    "SELECT GENERATED_SQL FROM AI_QUERY_CACHE WHERE QUESTION=?",
                    String.class,
                    normalize(question));
        } catch (Exception e) {
            return null;
        }
    }

    public void save(String question, String sql) {

        jdbcTemplate.update(
                "INSERT INTO AI_QUERY_CACHE(QUESTION,GENERATED_SQL) VALUES(?,?)",
                normalize(question), sql);
    }

    public void increaseHit(String question) {

        jdbcTemplate.update(
                "UPDATE AI_QUERY_CACHE SET HIT_COUNT=HIT_COUNT+1 WHERE QUESTION=?",
                normalize(question));
    }
}