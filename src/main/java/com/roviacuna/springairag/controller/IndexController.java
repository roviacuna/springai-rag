package com.roviacuna.springairag.controller;

import com.roviacuna.springairag.service.DocumentIndexService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@Slf4j
public class IndexController {

    private final DocumentIndexService documentIndexService;

    public IndexController(DocumentIndexService documentIndexService) {
        this.documentIndexService = documentIndexService;
    }

    @PostMapping("/index-upload/pdf")
    public ResponseEntity<Map<String, String>> uploadPdf(@RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "El archivo está vacío"));
        }

        if (file.getContentType() == null || !file.getContentType().startsWith("application/pdf")) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                    .body(Map.of("message", "El archivo debe ser un PDF"));
        }

        try {
            documentIndexService.indexDocument(file);
            return ResponseEntity.ok(Map.of("message", "Documento agregado correctamente"));

        } catch (IllegalArgumentException e) {
            // Validaciones del service (por ejemplo, PDF sin texto)
            return ResponseEntity.badRequest()
                    .body(Map.of("message", String.valueOf(e.getMessage())));

        } catch (Exception e) {
            log.error("Error al indexar el PDF '{}'", file.getOriginalFilename(), e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "No se pudo indexar el PDF"));
        }
    }
}
