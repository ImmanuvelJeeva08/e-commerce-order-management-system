package com.example.aicustomersupportservice.dto;

import java.util.List;

public record ChatRequest(
        String conversationId,
        String message,
        List<ChatMessage> history
) { }
