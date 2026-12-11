package com.tekclover.wms.core.controller.chatbot2;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PromptBuilderService {

    @Autowired
    private BusinessMetadataService metadataService;

    public String build(String question) {

        StringBuilder sb = new StringBuilder();

        sb.append("You are an expert Microsoft SQL Server developer.\n\n");
        sb.append("Database: WMS_ALMPROD\n\n");

        sb.append(metadataService.getPrompt());

        sb.append("\nQuestion:\n");
        sb.append(question);

        return sb.toString();
    }
}