package com.lingodrop.server.controller;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.lingodrop.server.dto.ChatMessageRequest;
import com.lingodrop.server.dto.JoinRoomRequest;
import com.lingodrop.server.dto.LanguageSwitchRequest;
import com.lingodrop.server.dto.PresenceEvent;
import com.lingodrop.server.dto.RoomParticipant;
import com.lingodrop.server.service.ChatFanOutService;
import com.lingodrop.server.service.RoomSessionRegistry;

@Controller 
public class ChatWebSocketController {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketController.class);

    private final RoomSessionRegistry registry;
    private final ChatFanOutService fanOutService;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatWebSocketController(RoomSessionRegistry registry, ChatFanOutService fanOutService, SimpMessagingTemplate messagingTemplate){
        this.registry = registry;
        this.fanOutService = fanOutService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat.join/{roomCode}")
    public void joinRoom(@DestinationVariable String roomCode, @Payload JoinRoomRequest request, SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        RoomParticipant participant = new RoomParticipant(sessionId, request.username(), request.preferredLanguage().toLowerCase());
        registry.addParticipant(roomCode, participant);

        PresenceEvent presenceEvent = new PresenceEvent(
            PresenceEvent.EventType.JOIN,
            request.username(),
            request.preferredLanguage().toLowerCase(),
            registry.getParticipants(roomCode),
            Instant.now()
        );

        messagingTemplate.convertAndSend("/topic/room/" + roomCode + "/events", presenceEvent);
        log.info("User [{}] joined room [{}]", request.username(), roomCode);
    }

    @MessageMapping("/chat.send/{roomCode}")
    public void sendMessage(@DestinationVariable String roomCode, @Payload ChatMessageRequest request, SimpMessageHeaderAccessor headerAccessor){
        String sessionId = headerAccessor.getSessionId();
        fanOutService.broadcastMessage(roomCode, sessionId, request);
    }

    @MessageMapping("/chat.switch-language/{roomCode}")
    public void switchLanguage(@DestinationVariable String roomCode, @Payload LanguageSwitchRequest request, SimpMessageHeaderAccessor headerAccessor){
        String sessionId = headerAccessor.getSessionId();
        String newLang = request.newLanguage().toLowerCase();

        boolean updated = registry.updateParticipantLanguage(sessionId, newLang);
        if(updated){
            String username = registry.getParticipants(roomCode).stream()
                    .filter(p -> p.sessionId().equals(sessionId))
                    .map(RoomParticipant::username)
                    .findFirst()
                    .orElse("Anonymous");

            PresenceEvent presenceEvent = new PresenceEvent(
                PresenceEvent.EventType.LANGUAGE_SWITCH,
                username,
                newLang,
                registry.getParticipants(roomCode),
                Instant.now()
            );
            messagingTemplate.convertAndSend("/topic/room/" + roomCode + "/events", presenceEvent);
        }
    }
}
