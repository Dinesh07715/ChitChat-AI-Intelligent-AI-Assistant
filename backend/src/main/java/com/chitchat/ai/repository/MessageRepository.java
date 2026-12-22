package com.chitchat.ai.repository;

import com.chitchat.ai.entity.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {
    List<Message> findByChatIdOrderByCreatedAtAsc(String chatId);
    void deleteByChatId(String chatId);
}
