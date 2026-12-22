package com.chitchat.ai.dto;

import com.chitchat.ai.entity.SenderType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class ChatDtos {
    public record CreateChatRequest(
            @Size(max = 120) String title) {}

    public record UpdateChatRequest(
            @NotBlank @Size(max = 120) String title) {}

    public record ChatResponse(String id, String title, Instant createdAt, Instant updatedAt) {}

    public record MessageRequest(
            @NotBlank @Size(max = 20000) String content,
            @Size(max = 64) String documentId) {}

    public record MessageResponse(
            String id, String chatId, String content, SenderType senderType, Instant createdAt) {}
}
