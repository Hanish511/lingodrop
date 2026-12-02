package com.lingodrop.server.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.lingodrop.server.dto.ChatMessageRequest;
import com.lingodrop.server.dto.JoinRoomRequest;
import com.lingodrop.server.dto.LanguageSwitchRequest;
import com.lingodrop.server.dto.PresenceEvent;
import com.lingodrop.server.service.ChatFanOutService;
import com.lingodrop.server.service.RoomSessionRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class ChatWebSocketControllerTest {

    private RoomSessionRegistry registry;

    @Mock 
    private ChatFanOutService fanOutService;

    @Mock 
    private SimpMessagingTemplate messagingTemplate;

    private ChatWebSocketController controller;

    @BeforeEach 
    void setUp(){
        registry = new RoomSessionRegistry();
        controller = new ChatWebSocketController(registry, fanOutService, messagingTemplate);
    }

    @Test 
    void shouldRegisterParticipantAndBroadcastJoinEvent(){
        String roomCode = "482019";
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create();
        headers.setSessionId("sess-test-1");

        JoinRoomRequest request = new JoinRoomRequest("Maria", "es");
        controller.joinRoom(roomCode, request, headers);
        
        assertThat(registry.getParticipants(roomCode)).hasSize(1);
        assertThat(registry.getParticipants(roomCode).get(0).username()).isEqualTo("Maria");

        ArgumentCaptor<PresenceEvent> captor = ArgumentCaptor.forClass(PresenceEvent.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/room/" + roomCode + "/events"), captor.capture());

        PresenceEvent event = captor.getValue();
        assertThat(event.type()).isEqualTo(PresenceEvent.EventType.JOIN);
        assertThat(event.username()).isEqualTo("Maria");
        assertThat(event.activeParticipants()).hasSize(1);
    }

    @Test 
    void shouldDelegateIncomingMessageToFanOutService(){
        String roomCode = "482019";
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create();
        headers.setSessionId("sess-test-1");

        ChatMessageRequest request = new ChatMessageRequest("Maria", "Hola a todos", "es");
        controller.sendMessage(roomCode, request, headers);

        verify(fanOutService).broadcastMessage(eq(roomCode), eq("sess-test-1"), eq(request));
    }

    @Test 
    void shouldUpdateLanguageAndBroadcastPresenceEvent(){
        String roomCode = "482019";
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create();
        headers.setSessionId("sess-test-1");

        controller.joinRoom(roomCode, new JoinRoomRequest("Maria", "es"), headers);

        controller.switchLanguage(roomCode, new LanguageSwitchRequest("fr"), headers);

        assertThat(registry.getParticipants(roomCode).get(0).preferredLanguage()).isEqualTo("fr");

        ArgumentCaptor<PresenceEvent> captor = ArgumentCaptor.forClass(PresenceEvent.class);
        verify(messagingTemplate, org.mockito.Mockito.times(2)).convertAndSend(eq("/topic/room/" + roomCode + "/events"), captor.capture());

        PresenceEvent lastEvent = captor.getAllValues().get(1);
        assertThat(lastEvent.type()).isEqualTo(PresenceEvent.EventType.LANGUAGE_SWITCH);
        assertThat(lastEvent.language()).isEqualTo("fr");
    }
}
