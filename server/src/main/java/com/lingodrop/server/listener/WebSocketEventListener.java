package com.lingodrop.server.listener;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import com.lingodrop.server.dto.PresenceEvent;
import com.lingodrop.server.service.RoomSessionRegistry;

@Component 
public class WebSocketEventListener {

    private static final Logger log = LoggerFactory.getLogger(WebSocketEventListener.class);

    private final RoomSessionRegistry registry;
    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketEventListener(RoomSessionRegistry registry, SimpMessagingTemplate messagingTemplate){
        this.registry = registry;
        this.messagingTemplate = messagingTemplate;
    }

    @EventListener 
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event){
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();

        if(sessionId == null){
            return;
        }

        registry.removeParticipant(sessionId).ifPresent(eviction -> {
            log.info("Disconnected session [{}] evicted from room [{}]", sessionId, eviction.roomCode());

            PresenceEvent leaveEvent = new PresenceEvent(
                PresenceEvent.EventType.LEAVE,
                eviction.participant().username(),
                eviction.participant().preferredLanguage(),
                registry.getParticipants(eviction.roomCode()),
                Instant.now()
            );

            messagingTemplate.convertAndSend("/topic/room" + eviction.roomCode() + "/events", leaveEvent);
        });
    }
}
