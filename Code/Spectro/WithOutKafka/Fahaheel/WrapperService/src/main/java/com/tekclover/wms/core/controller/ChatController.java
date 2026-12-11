package com.tekclover.wms.core.controller;

import com.tekclover.wms.core.controller.chatbot.ChatRequest;
import com.tekclover.wms.core.controller.chatbot.ChatService;
import com.tekclover.wms.core.controller.chatbot.IntentService;
import com.tekclover.wms.core.controller.chatbot.SchemaService;
import com.tekclover.wms.core.controller.chatbot2.ChatServiceV2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin("*")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private ChatServiceV2 chatServiceV2;


    @PostMapping("/chat")
    public Object chat(@RequestBody ChatRequest request){

        return chatService.ask(request.getQuestion());

    }

    @PostMapping("/chat/v2")
    public Object chatV2(@RequestBody ChatRequest request){

        return chatServiceV2.ask(request.getQuestion());

    }

    @Autowired
    private SchemaService schemaService;

    @GetMapping("/schema")
    public Object schema(){

        return schemaService.getColumns("tbliborder2");
    }

//    @Autowired
//    IntentService intentService;
//
//    @GetMapping("/intent")
//    public Object intent(String q){
//
//        return intentService.findTables(q);
//
//    }
}