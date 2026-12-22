package com.chitchat.ai.controller;

import com.chitchat.ai.dto.ChatDtos;
import com.chitchat.ai.service.ChatService;
import com.chitchat.ai.util.AuthenticationUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chats")
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ResponseEntity<ChatDtos.ChatResponse> create(@RequestBody(required = false) ChatDtos.CreateChatRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.createChat(currentUser(), request));
    }

    @GetMapping
    public List<ChatDtos.ChatResponse> listChats() {
        return chatService.listChats(currentUser());
    }

    @GetMapping("/{chatId}")
    public ChatDtos.ChatResponse getChat(@PathVariable String chatId) {
        return chatService.getChat(currentUser(), chatId);
    }

    @PutMapping("/{chatId}")
    public ChatDtos.ChatResponse updateChat(@PathVariable String chatId,
                                            @Valid @RequestBody ChatDtos.UpdateChatRequest request) {
        return chatService.updateChat(currentUser(), chatId, request);
    }

    @DeleteMapping("/{chatId}")
    public ResponseEntity<Void> deleteChat(@PathVariable String chatId) {
        chatService.deleteChat(currentUser(), chatId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{chatId}/messages")
    public List<ChatDtos.MessageResponse> getMessages(@PathVariable String chatId) {
        return chatService.getMessages(currentUser(), chatId);
    }

    @PostMapping("/{chatId}/messages")
    public ResponseEntity<ChatDtos.MessageResponse> sendMessage(@PathVariable String chatId,
                                                                @Valid @RequestBody ChatDtos.MessageRequest request) {
        return ResponseEntity.ok(chatService.sendMessage(currentUser(), chatId, request));
    }

    @PostMapping("/{chatId}/regenerate")
    public ChatDtos.MessageResponse regenerate(@PathVariable String chatId) {
        return chatService.regenerate(currentUser(), chatId);
    }

    private String currentUser() {
        return AuthenticationUtil.currentUserId();
    }
}
