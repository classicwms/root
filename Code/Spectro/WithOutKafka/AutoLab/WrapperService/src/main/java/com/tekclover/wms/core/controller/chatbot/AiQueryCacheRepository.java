package com.tekclover.wms.core.controller.chatbot;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AiQueryCacheRepository {

    @Autowired
    JdbcTemplate jdbcTemplate;

    public String findSql(String question){

        String sql =
                "SELECT GENERATED_SQL FROM AI_QUERY_CACHE WHERE QUESTION=?";

        try{
            return jdbcTemplate.queryForObject(
                    sql,
                    String.class,
                    question.toLowerCase().trim());

        }catch (Exception e){

            return null;

        }

    }

    public void save(String question,String generatedSql){

        String sql =
                "INSERT INTO AI_QUERY_CACHE(QUESTION,GENERATED_SQL) VALUES(?,?)";

        jdbcTemplate.update(
                sql,
                question.toLowerCase().trim(),
                generatedSql);

    }

    public void increaseHit(String question){

        jdbcTemplate.update(
                "UPDATE AI_QUERY_CACHE SET HIT_COUNT=HIT_COUNT+1 WHERE QUESTION=?",
                question.toLowerCase().trim());

    }

}