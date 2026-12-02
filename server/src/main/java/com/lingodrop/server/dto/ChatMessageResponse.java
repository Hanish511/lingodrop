package com.lingodrop.server.dto;

import java.time.Instant;

public record ChatMessageResponse(String senderUsername, String localizedText, String originalText, String sourceLanguage, String targetLanguage, Instant timestamp) {}
