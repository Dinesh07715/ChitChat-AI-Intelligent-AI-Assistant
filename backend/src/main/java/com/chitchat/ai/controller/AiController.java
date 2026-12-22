package com.chitchat.ai.controller;

import com.chitchat.ai.dto.AiDtos;
import com.chitchat.ai.entity.UsageLog;
import com.chitchat.ai.repository.UsageLogRepository;
import com.chitchat.ai.service.GeminiService;
import com.chitchat.ai.util.AuthenticationUtil;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final GeminiService geminiService;
    private final UsageLogRepository usageLogRepository;

    public AiController(GeminiService geminiService, UsageLogRepository usageLogRepository) {
        this.geminiService = geminiService;
        this.usageLogRepository = usageLogRepository;
    }

    @PostMapping("/code")
    public AiDtos.AiResponse code(@Valid @RequestBody AiDtos.PromptRequest request) {
        return generate("CODE", "You generate high-quality, secure code with brief explanations.", request);
    }

    @PostMapping("/summarize")
    public AiDtos.AiResponse summarize(@Valid @RequestBody AiDtos.PromptRequest request) {
        return generate("SUMMARIZE", "Summarize clearly. Preserve key facts and include a concise list of takeaways.", request);
    }

    @PostMapping("/interview")
    public AiDtos.AiResponse interview(@Valid @RequestBody AiDtos.PromptRequest request) {
        return generate("INTERVIEW", "Act as an expert interview coach. Ask focused questions and provide strong answer frameworks.", request);
    }

    @PostMapping("/email")
    public AiDtos.AiResponse email(@Valid @RequestBody AiDtos.PromptRequest request) {
        return generate("EMAIL", "Write a polished, natural and appropriately professional email.", request);
    }

    @PostMapping("/translate")
    public AiDtos.AiResponse translate(@Valid @RequestBody AiDtos.PromptRequest request) {
        return generate("TRANSLATE", "Translate accurately while preserving tone and nuance.", request);
    }

    @PostMapping("/study")
    public AiDtos.AiResponse study(@Valid @RequestBody AiDtos.PromptRequest request) {
        return generate("STUDY", "Create an effective study guide with explanations, examples and practice questions.", request);
    }

    private AiDtos.AiResponse generate(String requestType, String system, AiDtos.PromptRequest request) {
        String prompt = request.prompt();
        if (request.context() != null && !request.context().isBlank()) {
            prompt = "Context:\n" + request.context() + "\n\nTask:\n" + prompt;
        }
        String userId = AuthenticationUtil.currentUserId();
        String response = geminiService.generate(userId, system, prompt);
        usageLogRepository.save(UsageLog.builder().userId(userId).requestType(requestType)
                .tokenUsage((prompt.length() + response.length()) / 4).createdAt(Instant.now()).build());
        return new AiDtos.AiResponse(response);
    }
}
