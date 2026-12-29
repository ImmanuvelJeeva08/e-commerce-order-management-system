package com.example.aicustomersupportservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagRetrievalService {

    private final VectorStore vectorStore;

    public String retrieveRelevantPolicies(String question) {

        if (question == null || question.isBlank()) {
            return "";
        }

        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(4)
                .similarityThreshold(0.50)
                .filterExpression("category == 'policy'")
                .build();

        List<Document> documents = vectorStore.similaritySearch(searchRequest);

        if (documents == null || documents.isEmpty()) {
            return "";
        }

        return documents.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n\n"));
    }
}
