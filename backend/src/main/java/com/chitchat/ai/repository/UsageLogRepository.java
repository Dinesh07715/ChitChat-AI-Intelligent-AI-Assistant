package com.chitchat.ai.repository;

import com.chitchat.ai.entity.UsageLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface UsageLogRepository extends MongoRepository<UsageLog, String> {
    List<UsageLog> findTop50ByOrderByCreatedAtDesc();
    List<UsageLog> findTop20ByUserIdOrderByCreatedAtDesc(String userId);
    long countByUserId(String userId);
}
