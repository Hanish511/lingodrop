package com.lingodrop.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    String username,

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "Password must be atleast 6 characters")
    String password,

    @NotBlank(message = "Native language is required")
    @Size(max = 10, message = "Language code must not exceed 10 characters")
    String nativeLanguage
) {}
