package com.lingodrop.server.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.lingodrop.server.dto.ChatMessageRequest;
import com.lingodrop.server.dto.ChatMessageResponse;
import com.lingodrop.server.dto.RoomParticipant;

@ExtendWith(MockitoExtension.class)
public class ChatFanOutServiceTest {

    private RoomSessionRegistry registry;

    @Mock 
    private TranslationService translationService;

    @Mock 
    private SimpMessagingTemplate messagingTemplate;

    private ChatFanOutService fanOutService;

    @BeforeEach 
    void setUp() {
        registry = new RoomSessionRegistry();
        fanOutService = new ChatFanOutService(registry, translationService, messagingTemplate);
    }

    @Test 
    void shouldFanOutMessageConcurrentlyToDistinctLanguagesOnly() {
        String roomCode = "10492";

        RoomParticipant alice = new RoomParticipant("sess-alice", "Alice", "en");
        RoomParticipant xolo = new RoomParticipant("sess-xolo", "Xolo", "es");
        RoomParticipant peter = new RoomParticipant("sess-peter", "Peter", "es");
        RoomParticipant kento = new RoomParticipant("sess-kento", "Kento", "ja");

        registry.addParticipant(roomCode, alice);
        registry.addParticipant(roomCode, xolo);
        registry.addParticipant(roomCode, peter);
        registry.addParticipant(roomCode, kento);

        when(translationService.translate("Hello", "en", "es")).thenReturn("Hola");
        when(translationService.translate("Hello", "en", "ja")).thenReturn("こんにちは");

        ChatMessageRequest request = new ChatMessageRequest("Alice", "Hello", "en");

        CompletableFuture<Void> future = fanOutService.broadcastMessage(roomCode, "sess-alice", request);
        future.join();

        verify(translationService, times(1)).translate("Hello", "en", "es");
        verify(translationService, times(1)).translate("Hello", "en", "ja");
        verify(messagingTemplate).convertAndSend(eq("/topic/room/10492/en"), any(ChatMessageResponse.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/room/10492/es"), any(ChatMessageResponse.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/room/10492/ja"), any(ChatMessageResponse.class));
    }

    @Test 
    void shouldNotCallTranslationServiceIfRoomOnlyHasOneLanguage() {
        String roomCode = "999999";
        RoomParticipant alice = new RoomParticipant("sess-alice", "Alice", "en");
        RoomParticipant bob = new RoomParticipant("sess-bob", "Bob", "en");
        
        registry.addParticipant(roomCode, alice);
        registry.addParticipant(roomCode, bob);

        ChatMessageRequest request = new ChatMessageRequest("Alice", "Hello", "en");

        CompletableFuture<Void> future = fanOutService.broadcastMessage(roomCode, "sess-alice", request);
        future.join();

        verify(translationService, never()).translate(any(), any(), any());

        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/room/999999/en"), any(ChatMessageResponse.class));
    }
}
