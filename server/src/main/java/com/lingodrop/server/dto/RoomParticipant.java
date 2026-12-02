package com.lingodrop.server.dto;

public record RoomParticipant(String sessionId, String username, String preferredLanguage) {

    public RoomParticipant withPreferredLanguage(String newLanguage) {
        return new RoomParticipant(this.sessionId, this.username, newLanguage);
    }

}
