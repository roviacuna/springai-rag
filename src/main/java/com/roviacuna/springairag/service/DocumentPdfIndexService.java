package com.roviacuna.springairag.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class DocumentPdfIndexService implements DocumentIndexService {

    private final VectorStore vectorStore;

    public DocumentPdfIndexService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public void indexDocument(MultipartFile file) throws IOException {

        String source = Optional.ofNullable(file.getOriginalFilename()).orElse("unknown.pdf");

        // Recurso releíble y con nombre de archivo
        Resource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return source;
            }
        };

        // 1. READER: PDF -> un Document por página
        List<Document> documents = new PagePdfDocumentReader(resource).read();

        // Descarta páginas sin texto y normaliza espacios y saltos de línea repetidos
        List<Document> cleaned = documents.stream()
                .filter(d -> d.getText() != null && !d.getText().isBlank())
                .map(d -> new Document(d.getText().replaceAll("\\s+", " ").trim(), d.getMetadata()))
                .toList();

        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("El PDF no contiene texto (¿es un escaneo?): " + source);
        }

        // 2. SPLITTER: páginas -> chunks pequeños
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(150)
                .withMinChunkSizeChars(100)
                .withMinChunkLengthToEmbed(5)
                .withMaxNumChunks(10000)
                .withKeepSeparator(true)
                .build();

        List<Document> chunks = splitter.apply(cleaned);
        chunks.forEach(doc -> doc.getMetadata().put("source", source));

        // 3. VECTOR STORE: embeddings + guardado en pgvector
        vectorStore.add(chunks);

        log.info("Indexado '{}': {} páginas, {} chunks", source, documents.size(), chunks.size());
    }
}