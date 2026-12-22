package com.roviacuna.springairag.controller;

import com.roviacuna.springairag.service.RagService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    public record AskRequest(String question) {
    }

    @PostMapping("/rag/ask")
    public ResponseEntity<Map<String, String>> ask(@RequestBody AskRequest request) {

        if (request.question() == null || request.question().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "La pregunta no puede estar vacía"));
        }

        return ResponseEntity.ok(Map.of("answer", ragService.ask(request.question())));
    }
}