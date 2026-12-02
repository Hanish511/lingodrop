package com.lingodrop.server.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.lingodrop.server.dto.ChatMessageRequest;
import com.lingodrop.server.dto.ChatMessageResponse;
import com.lingodrop.server.dto.RoomParticipant;

@Service 
public class ChatFanOutService {

    private static final Logger log = LoggerFactory.getLogger(ChatFanOutService.class);

    private final RoomSessionRegistry registry;
    private final TranslationService translationService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatFanOutService(RoomSessionRegistry registry, TranslationService translationService, SimpMessagingTemplate messagingTemplate) {
        this.registry = registry;
        this.translationService = translationService;
        this.messagingTemplate = messagingTemplate;
    }

    public CompletableFuture<Void> broadcastMessage(String roomCode, String senderSessionId, ChatMessageRequest request){
        Instant now = Instant.now();
        String sourceLang = request.sourceLanguage().toLowerCase();

        Map<String, List<RoomParticipant>> subscribersByLang = registry.getSubscribersByLanguage(roomCode, senderSessionId);
        Set<String> targetLanguages = subscribersByLang.keySet();

        ChatMessageResponse originalPayload = new ChatMessageResponse(
                request.senderUsername(), 
                request.originalText(), 
                request.originalText(), 
                sourceLang, 
                sourceLang, 
                now
        );
        messagingTemplate.convertAndSend("/topic/room/" + roomCode + "/" + sourceLang, originalPayload);

        if(targetLanguages.isEmpty()){
            return CompletableFuture.completedFuture(null);
        }

        List<CompletableFuture<Void>> translationFutures = targetLanguages.stream()
                .filter(targetLang -> !targetLang.equalsIgnoreCase(sourceLang))
                .map(targetLang -> CompletableFuture.supplyAsync(() -> 
                        translationService.translate(request.originalText(), sourceLang, targetLang)
                ).thenAccept(translatedText -> {
                    ChatMessageResponse localizedPayload = new ChatMessageResponse(
                        request.senderUsername(),
                        translatedText,
                        request.originalText(),
                        sourceLang,
                        targetLang,
                        now
                    );

                    messagingTemplate.convertAndSend("/topic/room/" + roomCode + "/" + targetLang.toLowerCase(), localizedPayload);
                }).exceptionally(ex -> {
                    log.error("Failed to fan-out message for room [{}] to language [{}]: {}", roomCode, targetLang, ex.getMessage());
                    return null;
                }))
            .toList();
        
        return CompletableFuture.allOf(translationFutures.toArray(new CompletableFuture[0]));
    }

}
