package com.chitchat.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AiDtos {
    public record PromptRequest(
            @NotBlank @Size(max = 30000) String prompt,
            @Size(max = 30000) String context) {}

    public record AiResponse(String response) {}
}
