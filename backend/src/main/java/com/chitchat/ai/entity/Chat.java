package com.chitchat.ai.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document("chats")
public class Chat {
    @Id
    private String id;
    private String title;
    @Indexed
    private String userId;
    private Instant createdAt;
    private Instant updatedAt;
}
