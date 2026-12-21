package com.securenotes.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Locale;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

@Schema(description = "Information required to register a new account")
public record RegisterRequest(

    @Schema(description = "Valid email address", example = "user@example.com")
    @NotBlank
    @Email
    String email,

    @Schema(description = "Password with at least 8 characters and at most 72 UTF-8 bytes",
            example = "SecurePass123", minLength = 8, format = "password")
    @NotBlank
    @Size(min = 8)
    String password

) {
    public RegisterRequest {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }


    @AssertTrue(message = "Password must not exceed 72 UTF-8 bytes")
    public boolean isPasswordWithinBcryptLimit() {
        return password == null
            || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
