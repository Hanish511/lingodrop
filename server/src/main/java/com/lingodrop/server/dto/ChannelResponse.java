package com.lingodrop.server.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ChannelResponse(UUID id, String name, UUID createdBy, boolean isPrivate, OffsetDateTime createdAt) {}
