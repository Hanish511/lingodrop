package com.lingodrop.server.dto;

public record RoomValidationResponse(String roomCode, boolean isValid, int activeParticipants) {}
