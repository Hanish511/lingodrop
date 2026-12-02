package com.lingodrop.server.dto;

import java.time.Instant;
import java.util.List;

public record PresenceEvent(EventType type, String username, String language, List<RoomParticipant> activeParticipants, Instant timestamp) {

    public enum EventType{
        JOIN,
        LEAVE,
        LANGUAGE_SWITCH
    }
    
}
