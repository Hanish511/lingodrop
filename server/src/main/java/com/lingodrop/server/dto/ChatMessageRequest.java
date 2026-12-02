package com.lingodrop.server.dto;

public record ChatMessageRequest(String senderUsername, String originalText, String sourceLanguage) {}
