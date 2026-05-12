package com.rag.ai.chatbot.controller;

import com.rag.ai.chatbot.service.Assistant;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/bot")
public class RagController {

    private final Assistant assistant;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;

    public RagController(Assistant assistant, EmbeddingStore<TextSegment> embeddingStore, EmbeddingModel embeddingModel) {
        this.assistant = assistant;
        this.embeddingStore = embeddingStore;
        this.embeddingModel = embeddingModel;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        // 1. Load the PDF from the upload stream
        // Create an instance of the parser
        ApachePdfBoxDocumentParser parser = new ApachePdfBoxDocumentParser();

        // Use the instance to parse the input stream
        Document document = parser.parse(file.getInputStream());
        // 2. Break the document into chunks (500 characters each)
        DocumentSplitter splitter = DocumentSplitters.recursive(500, 50);
        List<TextSegment> segments = splitter.split(document);

        // 3. Convert text to vectors and save in RAM
        embeddingStore.addAll(embeddingModel.embedAll(segments).content(), segments);

        return ResponseEntity.ok("PDF processed successfully!");
    }

    @GetMapping("/ask")
    public String ask(@RequestParam String question) {
        // This automatically performs the 'Retrieval' part of RAG
        return assistant.chat(question);
    }
}