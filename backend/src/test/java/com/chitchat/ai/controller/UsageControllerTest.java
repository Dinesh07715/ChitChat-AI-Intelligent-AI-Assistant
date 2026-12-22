package com.chitchat.ai.controller;

import com.chitchat.ai.entity.UsageLog;
import com.chitchat.ai.repository.UsageLogRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsageControllerTest {
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void limitsUsageResponseToTheAuthenticatedUser() {
        UsageLogRepository repository = mock(UsageLogRepository.class);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user-1", null, List.of()));
        when(repository.countByUserId("user-1")).thenReturn(3L);
        when(repository.findTop20ByUserIdOrderByCreatedAtDesc("user-1")).thenReturn(List.of(
                UsageLog.builder().userId("user-1").requestType("CHAT").tokenUsage(10)
                        .createdAt(Instant.parse("2026-01-01T00:00:00Z")).build()));

        var response = new UsageController(repository).myUsage();

        assertEquals(3L, response.get("totalRequests"));
        assertEquals(1, ((List<?>) response.get("recentActivity")).size());
        verify(repository).findTop20ByUserIdOrderByCreatedAtDesc("user-1");
    }
}
