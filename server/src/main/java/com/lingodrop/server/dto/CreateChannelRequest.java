package com.lingodrop.server.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateChannelRequest(
    @NotBlank(message = "Channel name is required")
    @Size(max = 100, message = "Channel name cannot exceed 100 characters")
    String name,
    UUID createdBy,
    boolean isPrivate
) {}
