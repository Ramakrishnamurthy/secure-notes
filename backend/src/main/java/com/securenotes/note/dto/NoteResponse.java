package com.securenotes.note.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Stored note information")
public record NoteResponse(

    @Schema(description = "Unique note identifier", example = "550e8400-e29b-41d4-a716-446655440000")
    UUID id,

    @Schema(description = "Note key or title", example = "meeting-notes")
    String key,

    @Schema(description = "Note content", example = "Discuss project milestones")
    String value,

    @Schema(description = "Note creation timestamp", example = "2026-12-16T10:30:00Z")
    Instant createdAt,

    @Schema(description = "Last update timestamp", example = "2026-12-16T11:00:00Z")
    Instant updatedAt

) {}
