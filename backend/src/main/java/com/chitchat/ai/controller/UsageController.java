package com.chitchat.ai.controller;

import com.chitchat.ai.entity.UsageLog;
import com.chitchat.ai.repository.UsageLogRepository;
import com.chitchat.ai.util.AuthenticationUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/usage")
public class UsageController {
    private final UsageLogRepository usageLogRepository;

    public UsageController(UsageLogRepository usageLogRepository) {
        this.usageLogRepository = usageLogRepository;
    }

    @GetMapping("/me")
    public Map<String, Object> myUsage() {
        String userId = AuthenticationUtil.currentUserId();
        List<Map<String, Object>> recentActivity = usageLogRepository
                .findTop20ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(UsageController::toActivity)
                .toList();
        return Map.of("totalRequests", usageLogRepository.countByUserId(userId),
                "recentActivity", recentActivity);
    }

    private static Map<String, Object> toActivity(UsageLog usageLog) {
        return Map.of(
                "requestType", usageLog.getRequestType(),
                "estimatedTokens", usageLog.getTokenUsage() == null ? 0 : usageLog.getTokenUsage(),
                "createdAt", usageLog.getCreatedAt() == null ? Instant.EPOCH : usageLog.getCreatedAt());
    }
}
