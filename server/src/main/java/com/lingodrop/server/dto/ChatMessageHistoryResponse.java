package com.lingodrop.server.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ChatMessageHistoryResponse(UUID id, UUID senderId, String senderUsername, String originalText, String sourceLanguage, OffsetDateTime createdAt) {}
