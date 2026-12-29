package com.example.aicustomersupportservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagIngestionService implements ApplicationRunner {

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) throws Exception {

        Long existingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vector_store",
                Long.class
        );

        if (existingCount != null && existingCount > 0) {
            log.info("Vector store already contains {} documents. Skipping ingestion.",
                    existingCount);
            return;
        }

        Resource[] resources =
                new PathMatchingResourcePatternResolver()
                        .getResources("classpath:/policies/*.md");

        if (resources.length == 0) {
            log.warn("No policy documents found.");
            return;
        }

        List<Document> documents = new ArrayList<>();

        for (Resource resource : resources) {

            String content;

            try (var inputStream = resource.getInputStream()) {
                content = new String(
                        inputStream.readAllBytes(),
                        StandardCharsets.UTF_8
                );
            }

            if (content.isBlank()) {
                continue;
            }

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", resource.getFilename());
            metadata.put("category", "policy");

            documents.add(new Document(content, metadata));

            log.info("Loaded policy: {}", resource.getFilename());
        }

        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(500)
                .withChunkOverlap(50)
                .withMinChunkSizeChars(100)
                .withMinChunkLengthToEmbed(20)
                .build();

        List<Document> chunks = splitter.apply(documents);

        if (chunks.isEmpty()) {
            log.warn("No policy chunks generated.");
            return;
        }

        vectorStore.add(chunks);

        log.info("Successfully ingested {} policy chunks.", chunks.size());
    }
}
