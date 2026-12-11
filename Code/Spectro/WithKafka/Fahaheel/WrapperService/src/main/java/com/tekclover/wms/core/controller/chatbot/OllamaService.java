package com.tekclover.wms.core.controller.chatbot;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class OllamaService {

    @Autowired
    private RestTemplate restTemplate;

    private static final String URL = "http://127.0.0.1:11434/api/generate";

    public String generate(String question) {

        String prompt =
                "You are an expert Microsoft SQL Server developer.\n\n" +

                        "Database: WMS_ALMPROD\n\n" +

                        "Rules:\n" +
                        "1. Generate ONLY SQL Server SELECT queries.\n" +
                        "2. Never generate INSERT, UPDATE, DELETE, DROP, ALTER or TRUNCATE.\n" +
                        "3. Return ONLY the SQL query.\n" +
                        "4. Do not include explanations.\n" +
//                        "5. Do not use markdown.\n" +
//                        "6. Use only the tables below.\n\n" +
//
//                        "Tables:\n" +
                        "Table: tbliborder2\n" +
//                        "Purpose: Inbound Orders\n" +
                        "\n" +
                        "Columns:\n" +
                        "- order_id\n" +
                        "- order_received_on\n" +
                        "- processed_status_id\n" +
//                        "- warehouseid \n" +

                    //    "- tblgrline : Goods Receipt\n" +
                    //    "- tblputawayline : Putaway Confirmation\n\n" +

                        "Question:\n" +
                        question;

        log.info("Prompt" + prompt);
        OllamaRequest request = new OllamaRequest();
//        request.setModel("qwen3:8b");
        request.setModel("qwen2.5:7b");
        request.setPrompt(prompt);
        request.setStream(false);

        OllamaResponse response =
                restTemplate.postForObject(
                        URL,
                        request,
                        OllamaResponse.class);

        return response.getResponse();
    }


//    @Autowired
//    private PromptBuilderService promptBuilderService;
//
//    public String generate(String question){
//
//        String prompt = promptBuilderService.buildPrompt(question);
//
//        System.out.println("===== PROMPT =====");
//        System.out.println(prompt);
//
//        OllamaRequest request = new OllamaRequest();
//        request.setModel("qwen2.5:7b");
//        request.setPrompt(prompt);
//        request.setStream(false);
//
//        OllamaResponse response =
//                restTemplate.postForObject(
//                        URL,
//                        request,
//                        OllamaResponse.class);
//
//        return response.getResponse();
//    }
}