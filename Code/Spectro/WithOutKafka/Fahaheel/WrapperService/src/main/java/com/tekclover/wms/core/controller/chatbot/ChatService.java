package com.tekclover.wms.core.controller.chatbot;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    @Autowired
    private OllamaService ollamaService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

//    public Object ask(String question){
//
//        String sql = ollamaService.generate(question);
//
//        System.out.println(sql);
//
//        return jdbcTemplate.queryForList(sql);
//
//    }

//    public Object ask(String question){
//
//        long start = System.currentTimeMillis();
//
//        long aiStart = System.currentTimeMillis();
//        String sql = ollamaService.generate(question);
//        long aiEnd = System.currentTimeMillis();
//        sql = sql.replace("```sql", "");
//        sql = sql.replace("```", "");
//        sql = sql.trim();
//        System.out.println("Generated SQL:");
//        System.out.println(sql);
//        System.out.println("AI Time : " + (aiEnd - aiStart) + " ms");
//
//        long dbStart = System.currentTimeMillis();
//        Object result = jdbcTemplate.queryForList(sql);
//        long dbEnd = System.currentTimeMillis();
//
//        System.out.println("DB Time : " + (dbEnd - dbStart) + " ms");
//        System.out.println("Total Time : " + (dbEnd - start) + " ms");
//
//        return result;
//    }

// 3 working
    @Autowired
    private IntentService intentService;

    @Autowired
    private SqlTemplateService sqlTemplateService;
//
//    public Object ask(String question) {
//
//        long totalStart = System.currentTimeMillis();
//
//        long aiStart = System.currentTimeMillis();
//
//        QueryIntent intent = intentService.parse(question);
//
//        String sql = sqlTemplateService.build(intent);
//
//        long aiEnd = System.currentTimeMillis();
//
//        if (sql == null) {
//
//            aiStart = System.currentTimeMillis();
//
//            sql = ollamaService.generate(question);
//
//            aiEnd = System.currentTimeMillis();
//
//            sql = sql.replace("```sql", "")
//                    .replace("```", "")
//                    .trim();
//
//            System.out.println("===== AI Generated SQL =====");
//            System.out.println(sql);
//            System.out.println("AI Time : " + (aiEnd - aiStart) + " ms");
//
//        } else {
//
//            System.out.println("===== Template SQL =====");
//            System.out.println(sql);
//            System.out.println("Template Time : " + (aiEnd - aiStart) + " ms");
//        }
//
//        long dbStart = System.currentTimeMillis();
//
//        Object result = jdbcTemplate.queryForList(sql);
//
//        long dbEnd = System.currentTimeMillis();
//
//        System.out.println("DB Time : " + (dbEnd - dbStart) + " ms");
//        System.out.println("Total Time : " + (dbEnd - totalStart) + " ms");
//
//        return result;
//    }


    @Autowired
    private AiQueryCacheRepository cacheRepository;
    //----------------------------
    public Object ask(String question) {

        long totalStart = System.currentTimeMillis();

        // 1. Template Engine
        QueryIntent intent = intentService.parse(question);
        String sql = sqlTemplateService.build(intent);

        // 2. Template miss -> DB Cache
        if (sql == null) {

            sql = cacheRepository.findSql(question);

            if (sql != null) {

                System.out.println("===== DB CACHE HIT =====");
                cacheRepository.increaseHit(question);

            } else {

                System.out.println("===== OLLAMA =====");

                long aiStart = System.currentTimeMillis();

                sql = ollamaService.generate(question);

                long aiEnd = System.currentTimeMillis();

                sql = sql.replace("```sql", "")
                        .replace("```", "")
                        .trim();

                System.out.println(sql);
                System.out.println("AI Time : " + (aiEnd - aiStart) + " ms");

                cacheRepository.save(question, sql);
            }

        } else {

            System.out.println("===== TEMPLATE =====");
            System.out.println(sql);
        }

        long dbStart = System.currentTimeMillis();

        Object result = jdbcTemplate.queryForList(sql);

        long dbEnd = System.currentTimeMillis();

        System.out.println("DB Time : " + (dbEnd - dbStart) + " ms");
        System.out.println("Total Time : " + (dbEnd - totalStart) + " ms");

        return result;
    }
}