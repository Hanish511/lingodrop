package com.lingodrop.server.dto;

import java.time.Instant;

public record CasualRoomResponse(String roomCode, Instant createdAt) {}
