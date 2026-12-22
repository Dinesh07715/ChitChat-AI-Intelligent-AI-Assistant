package com.chitchat.ai.controller;

import com.chitchat.ai.repository.ChatRepository;
import com.chitchat.ai.repository.UsageLogRepository;
import com.chitchat.ai.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserRepository userRepository;
    private final ChatRepository chatRepository;
    private final UsageLogRepository usageLogRepository;

    public AdminController(UserRepository userRepository, ChatRepository chatRepository,
                           UsageLogRepository usageLogRepository) {
        this.userRepository = userRepository;
        this.chatRepository = chatRepository;
        this.usageLogRepository = usageLogRepository;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return Map.of(
                "totalUsers", userRepository.count(),
                "totalConversations", chatRepository.count(),
                "totalAiRequests", usageLogRepository.count());
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users() {
        return userRepository.findAll().stream().map(user -> Map.<String, Object>of(
                "id", user.getId(),
                "name", user.getName(),
                "email", user.getEmail(),
                "role", user.getRole().name(),
                "createdAt", user.getCreatedAt().toString())).toList();
    }

    @GetMapping("/usage")
    public Map<String, Object> usage() {
        return Map.of("totalRequests", usageLogRepository.count(),
                "recentActivity", usageLogRepository.findTop50ByOrderByCreatedAtDesc());
    }
}
