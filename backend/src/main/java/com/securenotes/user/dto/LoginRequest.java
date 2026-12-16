package com.securenotes.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "User login credentials")
public record LoginRequest(

    @Schema(description = "Registered email address", example = "user@example.com")
    @NotBlank @Email String email,

    @Schema(description = "Account password", example = "SecurePass123", format = "password")
    @NotBlank String password

) {}
