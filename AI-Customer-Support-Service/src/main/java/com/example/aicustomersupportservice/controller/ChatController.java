package com.example.aicustomersupportservice.controller;

import com.example.aicustomersupportservice.dto.ChatRequest;
import com.example.aicustomersupportservice.dto.ChatResponse;
import com.example.aicustomersupportservice.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatService chatService;

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest chatRequest,
                             JwtAuthenticationToken authentication) {
        var roles = authentication.getToken().getClaimAsStringList("roles");
        if (roles == null || !roles.contains("ROLE_CUSTOMER")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Customer access is required.");
        }

        String response = chatService.chat(
                chatRequest,
                authentication.getToken().getTokenValue(),
                authentication.getToken().getSubject()
        );
        return new ChatResponse(response);
    }
}
