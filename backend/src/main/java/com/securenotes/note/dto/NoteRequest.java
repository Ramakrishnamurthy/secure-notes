package com.securenotes.note.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Information required to create or update a note")
public record NoteRequest(

    @Schema(description = "Note key or title", example = "meeting-notes", maxLength = 200)
    @NotBlank
    @Size(max = 200)
    String key,

    @Schema(description = "Note content", example = "Discuss project milestones", maxLength = 10000)
    @NotBlank
    @Size(max = 10000)
    String value

) {}
