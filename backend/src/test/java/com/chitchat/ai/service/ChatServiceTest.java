package com.chitchat.ai.service;

import com.chitchat.ai.dto.ChatDtos;
import com.chitchat.ai.entity.Chat;
import com.chitchat.ai.entity.Message;
import com.chitchat.ai.entity.SenderType;
import com.chitchat.ai.repository.ChatRepository;
import com.chitchat.ai.repository.MessageRepository;
import com.chitchat.ai.repository.UsageLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private UsageLogRepository usageLogRepository;
    @Mock
    private GeminiService geminiService;
    @Mock
    private DocumentService documentService;

    @Test
    void sendsConversationHistoryToGemini() {
        Chat chat = Chat.builder().id("chat-1").title("Project").userId("user-1")
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
        when(chatRepository.findByIdAndUserId("chat-1", "user-1")).thenReturn(java.util.Optional.of(chat));
        when(documentService.getDocumentText("user-1", null)).thenReturn(null);
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> {
            Message message = invocation.getArgument(0);
            message.setId("saved-" + message.getSenderType());
            return message;
        });
        when(messageRepository.findByChatIdOrderByCreatedAtAsc("chat-1")).thenReturn(List.of(
                Message.builder().chatId("chat-1").content("Earlier question")
                        .senderType(SenderType.USER).createdAt(Instant.now()).build(),
                Message.builder().chatId("chat-1").content("Earlier answer")
                        .senderType(SenderType.AI).createdAt(Instant.now()).build(),
                Message.builder().chatId("chat-1").content("Follow-up question")
                        .senderType(SenderType.USER).createdAt(Instant.now()).build()));
        when(geminiService.generateConversation(any(), any(), any())).thenReturn("Follow-up answer");
        when(chatRepository.save(any(Chat.class))).thenReturn(chat);

        ChatDtos.MessageResponse response = new ChatService(chatRepository, messageRepository,
                usageLogRepository, geminiService, documentService).sendMessage("user-1", "chat-1",
                new ChatDtos.MessageRequest("Follow-up question", null));

        ArgumentCaptor<List<GeminiService.ConversationTurn>> turns = ArgumentCaptor.forClass(List.class);
        verify(geminiService).generateConversation(any(), any(), turns.capture());
        assertEquals(List.of("user", "model", "user"),
                turns.getValue().stream().map(GeminiService.ConversationTurn::role).toList());
        assertEquals(List.of("Earlier question", "Earlier answer", "Follow-up question"),
                turns.getValue().stream().map(GeminiService.ConversationTurn::text).toList());
        assertEquals("Follow-up answer", response.content());
    }
}
