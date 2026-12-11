package com.tekclover.wms.core.controller.chatbot2;

import com.tekclover.wms.core.controller.chatbot.OllamaRequest;
import com.tekclover.wms.core.controller.chatbot.OllamaResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class OllamaServiceV2 {

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private PromptBuilderService promptBuilder;

    private static final String URL = "http://127.0.0.1:11434/api/generate";

    public String generate(String question) {

        String prompt = promptBuilder.build(question);

        log.info("Prompt:\n{}", prompt);

        OllamaRequest request = new OllamaRequest();
//        request.setModel("qwen2.5:3b"); // 3B is faster for CPU server
        request.setModel("qwen2.5:7b");
        request.setPrompt(prompt);
        request.setStream(false);

        OllamaResponse response = restTemplate.postForObject(
                URL, request, OllamaResponse.class);

        return response.getResponse();
    }
}