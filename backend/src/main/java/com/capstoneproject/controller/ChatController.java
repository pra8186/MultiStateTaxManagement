package com.capstoneproject.controller;

import com.capstoneproject.dto.ChatMessageDto;
import com.capstoneproject.dto.ChatRequest;
import com.capstoneproject.dto.ChatResponse;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatMessageDto>> history(
            @RequestParam("taxYear")
            @Min(value = 2000, message = "Tax year must be 2000 or later")
            @Max(value = 2100, message = "Tax year must be 2100 or earlier")
            int taxYear) {
        return ResponseEntity.ok(chatService.getHistory(currentUserId(), taxYear));
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        UUID userId = currentUserId();
        return ResponseEntity.ok(chatService.chat(userId, request));
    }

    private UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new AuthFailedException("Not authenticated");
        }
        return userId;
    }
}
