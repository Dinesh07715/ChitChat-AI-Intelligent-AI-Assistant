package com.chitchat.ai.service;

import com.chitchat.ai.dto.ChatDtos;
import com.chitchat.ai.entity.Chat;
import com.chitchat.ai.entity.Message;
import com.chitchat.ai.entity.SenderType;
import com.chitchat.ai.entity.UsageLog;
import com.chitchat.ai.exception.ApiException;
import com.chitchat.ai.repository.ChatRepository;
import com.chitchat.ai.repository.MessageRepository;
import com.chitchat.ai.repository.UsageLogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class ChatService {
    private final ChatRepository chatRepository;
    private final MessageRepository messageRepository;
    private final UsageLogRepository usageLogRepository;
    private final GeminiService geminiService;
    private final DocumentService documentService;

    public ChatService(ChatRepository chatRepository, MessageRepository messageRepository,
                       UsageLogRepository usageLogRepository, GeminiService geminiService,
                       DocumentService documentService) {
        this.chatRepository = chatRepository;
        this.messageRepository = messageRepository;
        this.usageLogRepository = usageLogRepository;
        this.geminiService = geminiService;
        this.documentService = documentService;
    }

    public ChatDtos.ChatResponse createChat(String userId, ChatDtos.CreateChatRequest request) {
        Instant now = Instant.now();
        Chat chat = Chat.builder()
                .title(request == null || request.title() == null || request.title().isBlank()
                        ? "New conversation" : request.title().trim())
                .userId(userId)
                .createdAt(now)
                .updatedAt(now)
                .build();
        chat = chatRepository.save(chat);
        return toChat(chat);
    }

    public List<ChatDtos.ChatResponse> listChats(String userId) {
        return chatRepository.findByUserIdOrderByUpdatedAtDesc(userId).stream().map(this::toChat).toList();
    }

    public ChatDtos.ChatResponse getChat(String userId, String chatId) {
        return toChat(ownedChat(userId, chatId));
    }

    public ChatDtos.ChatResponse updateChat(String userId, String chatId, ChatDtos.UpdateChatRequest request) {
        Chat chat = ownedChat(userId, chatId);
        chat.setTitle(request.title().trim());
        chat.setUpdatedAt(Instant.now());
        return toChat(chatRepository.save(chat));
    }

    public void deleteChat(String userId, String chatId) {
        Chat chat = ownedChat(userId, chatId);
        messageRepository.deleteByChatId(chat.getId());
        chatRepository.delete(chat);
    }

    public List<ChatDtos.MessageResponse> getMessages(String userId, String chatId) {
        ownedChat(userId, chatId);
        return messageRepository.findByChatIdOrderByCreatedAtAsc(chatId).stream().map(this::toMessage).toList();
    }

    public ChatDtos.MessageResponse sendMessage(String userId, String chatId, ChatDtos.MessageRequest request) {
        Chat chat = ownedChat(userId, chatId);
        String documentText = documentService.getDocumentText(userId, request.documentId());
        String currentPrompt = request.content().trim();
        if (documentText != null) {
            currentPrompt = "Document context (use only when relevant):\n" +
                    documentText.substring(0, Math.min(documentText.length(), 12000)) +
                    "\n\nQuestion:\n" + currentPrompt;
        }

        Instant now = Instant.now();
        Message userMessage = Message.builder()
                .chatId(chatId).userId(userId).content(request.content().trim())
                .senderType(SenderType.USER).createdAt(now).build();
        messageRepository.save(userMessage);

        String system = "You are ChitChat AI, a helpful, accurate and concise assistant.";
        List<Message> history = messageRepository.findByChatIdOrderByCreatedAtAsc(chatId);
        List<GeminiService.ConversationTurn> turns =
                toTurns(history, history.size() - 1, currentPrompt);
        String answer = geminiService.generateConversation(userId, system, turns);

        Message aiMessage = Message.builder()
                .chatId(chatId).userId(userId).content(answer)
                .senderType(SenderType.AI).createdAt(Instant.now()).build();
        aiMessage = messageRepository.save(aiMessage);
        usageLogRepository.save(UsageLog.builder().userId(userId).requestType("CHAT")
                .tokenUsage((currentPrompt.length() + answer.length()) / 4).createdAt(Instant.now()).build());
        if ("New conversation".equals(chat.getTitle())) {
            chat.setTitle(generateTitle(request.content()));
        }
        chat.setUpdatedAt(Instant.now());
        chatRepository.save(chat);
        return toMessage(aiMessage);
    }

    public ChatDtos.MessageResponse regenerate(String userId, String chatId) {
        ownedChat(userId, chatId);
        List<Message> messages = messageRepository.findByChatIdOrderByCreatedAtAsc(chatId);
        int lastUserIndex = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getSenderType() == SenderType.USER) {
                lastUserIndex = i;
                break;
            }
        }
        if (lastUserIndex < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "There is no message to regenerate.");
        }
        List<GeminiService.ConversationTurn> turns = toTurns(messages, lastUserIndex, null);
        String answer = geminiService.generateConversation(userId,
                "You are ChitChat AI. Give a fresh, accurate, helpful response.", turns);
        Message aiMessage = messageRepository.save(Message.builder()
                .chatId(chatId).userId(userId).content(answer)
                .senderType(SenderType.AI).createdAt(Instant.now()).build());
        usageLogRepository.save(UsageLog.builder().userId(userId).requestType("CHAT_REGENERATE")
                .tokenUsage((turns.stream().mapToInt(turn -> turn.text().length()).sum() + answer.length()) / 4)
                .createdAt(Instant.now()).build());
        return toMessage(aiMessage);
    }

    private List<GeminiService.ConversationTurn> toTurns(List<Message> messages, int endIndex, String finalUserPrompt) {
        int startIndex = Math.max(0, endIndex - 19);
        List<GeminiService.ConversationTurn> turns = new ArrayList<>(endIndex - startIndex + 1);
        for (int i = startIndex; i <= endIndex; i++) {
            Message message = messages.get(i);
            String role = message.getSenderType() == SenderType.AI ? "model" : "user";
            String content = i == endIndex && finalUserPrompt != null ? finalUserPrompt : message.getContent();
            turns.add(new GeminiService.ConversationTurn(role, content));
        }
        return turns;
    }

    private Chat ownedChat(String userId, String chatId) {
        return chatRepository.findByIdAndUserId(chatId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found."));
    }

    private String generateTitle(String content) {
        String title = content.replaceAll("\\s+", " ").trim();
        return title.length() <= 48 ? title : title.substring(0, 48) + "...";
    }

    private ChatDtos.ChatResponse toChat(Chat chat) {
        return new ChatDtos.ChatResponse(chat.getId(), chat.getTitle(), chat.getCreatedAt(), chat.getUpdatedAt());
    }

    private ChatDtos.MessageResponse toMessage(Message message) {
        return new ChatDtos.MessageResponse(message.getId(), message.getChatId(), message.getContent(),
                message.getSenderType(), message.getCreatedAt());
    }
}
