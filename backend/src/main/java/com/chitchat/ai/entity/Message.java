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
@Document("messages")
@CompoundIndex(name = "chat_created_idx", def = "{'chatId': 1, 'createdAt': 1}")
public class Message {
    @Id
    private String id;
    private String chatId;
    private String userId;
    private String content;
    private SenderType senderType;
    private Instant createdAt;
}
