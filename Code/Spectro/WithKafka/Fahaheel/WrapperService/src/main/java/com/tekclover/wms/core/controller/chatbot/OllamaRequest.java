package com.tekclover.wms.core.controller.chatbot;


import lombok.Data;

@Data
public class OllamaRequest {

    private String model;

    private String prompt;

    private boolean stream;

    // getters setters

}