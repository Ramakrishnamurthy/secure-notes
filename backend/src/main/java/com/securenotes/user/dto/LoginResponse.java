package com.securenotes.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "JWT authentication response")
public record LoginResponse(

    @Schema(description = "Signed JWT access token")
    String accessToken,

    @Schema(description = "Authentication scheme", example = "Bearer")
    String tokenType

) {}
