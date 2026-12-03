package com.lingodrop.server.dto;

import java.util.UUID;

public record AuthResponse(UUID id, String username, String nativeLanguage) {}
