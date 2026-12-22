package com.chitchat.ai.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("usage_logs")
@CompoundIndex(name = "usage_user_created_idx", def = "{'userId': 1, 'createdAt': -1}")
public class UsageLog {
    @Id
    private String id;
    private String userId;
    private String requestType;
    private Integer tokenUsage;
    private Instant createdAt;
}
