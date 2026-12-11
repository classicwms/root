package com.tekclover.wms.core.controller.chatbot2;

import com.tekclover.wms.core.controller.chatbot.IntentService;
import com.tekclover.wms.core.controller.chatbot.QueryIntent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ChatServiceV2 {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private IntentService intentService;

    @Autowired
    private SqlTemplateServiceV2 sqlTemplateService;

    @Autowired
    private AiQueryCacheRepositoryV2 cacheRepository;

    @Autowired
    private OllamaServiceV2 ollamaService;

    @Autowired
    private SqlValidatorServiceV2 sqlValidator;

    public Object ask(String question) {

        long totalStart = System.currentTimeMillis();

        QueryIntent intent = intentService.parse(question);
        String sql = sqlTemplateService.build(intent);

        if (sql != null) {

            log.info("===== TEMPLATE HIT =====");

        } else {

            sql = cacheRepository.findSql(question);

            if (sql != null) {

                log.info("===== DB CACHE HIT =====");
                cacheRepository.increaseHit(question);

            } else {

                log.info("===== OLLAMA =====");

                long aiStart = System.currentTimeMillis();

                sql = ollamaService.generate(question);

                long aiEnd = System.currentTimeMillis();

                sql = sqlValidator.validateAndClean(sql);

                log.info("Generated SQL: {}", sql);
                log.info("AI Time: {} ms", aiEnd - aiStart);

                cacheRepository.save(question, sql);
            }
        }

        long dbStart = System.currentTimeMillis();

        Object result = jdbcTemplate.queryForList(sql);

        long dbEnd = System.currentTimeMillis();

        log.info("DB Time: {} ms", dbEnd - dbStart);
        log.info("Total Time: {} ms", dbEnd - totalStart);

        return result;
    }
}