package com.chitchat.ai.repository;

import com.chitchat.ai.entity.Chat;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ChatRepository extends MongoRepository<Chat, String> {
    List<Chat> findByUserIdOrderByUpdatedAtDesc(String userId);
    Optional<Chat> findByIdAndUserId(String id, String userId);
}
