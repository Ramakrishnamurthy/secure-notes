package com.securenotes.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "User account information")
public record UserResponse(

    @Schema(description = "Unique user identifier", example = "550e8400-e29b-41d4-a716-446655440000")
    UUID id,

    @Schema(description = "Registered email address", example = "user@example.com")
    String email,

    @Schema(description = "Account creation timestamp", example = "2026-12-16T10:30:00Z")
    Instant createdAt

) {}
