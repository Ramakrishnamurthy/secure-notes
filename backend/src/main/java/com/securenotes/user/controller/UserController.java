package com.securenotes.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import com.securenotes.user.dto.UserResponse;
import com.securenotes.user.entity.UserEntity;
import com.securenotes.user.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Users", description = "User account information")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Get current user", description = "Returns the profile of the authenticated user.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "User profile returned",
            content = @Content(schema = @Schema(implementation = UserResponse.class))),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping("/me")
    public UserResponse getCurrentUser(Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        UserEntity user = userService.findById(userId);

        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getCreatedAt()
        );
    }
}
