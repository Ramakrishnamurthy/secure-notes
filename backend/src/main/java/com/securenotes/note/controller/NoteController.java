package com.securenotes.note.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import com.securenotes.note.dto.NoteRequest;
import com.securenotes.note.dto.NoteResponse;
import com.securenotes.note.entity.NoteEntity;
import com.securenotes.note.service.NoteService;
import com.securenotes.common.exception.InvalidRequestException;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Notes", description = "Create and manage personal notes")
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @Operation(summary = "Create a note", description = "Creates a note owned by the authenticated user.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Note created",
            content = @Content(schema = @Schema(implementation = NoteResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid note data"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse create(
            @Valid @RequestBody NoteRequest request,
            Authentication authentication) {
        UUID ownerId = UUID.fromString(authentication.getName());
        return toResponse(noteService.create(
            request.key(), request.value(), ownerId));
    }

    @Operation(summary = "List notes", description = "Returns the authenticated user's notes in paginated form, newest first.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Notes returned"),
        @ApiResponse(responseCode = "400", description = "Invalid pagination parameters"),
        @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    @GetMapping
    public Page<NoteResponse> findAll(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidRequestException("Invalid pagination parameters");
        }

        UUID ownerId = UUID.fromString(authentication.getName());

        var pageable = PageRequest.of(
            page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));

        return noteService.findAll(ownerId, pageable)
            .map(this::toResponse);
    }

    @Operation(summary = "Get a note", description = "Returns a note belonging to the authenticated user.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Note returned",
            content = @Content(schema = @Schema(implementation = NoteResponse.class))),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "404", description = "Note not found")
    })
    @GetMapping("/{id}")
    public NoteResponse findById(
            @PathVariable UUID id, Authentication authentication) {
        UUID ownerId = UUID.fromString(authentication.getName());
        return toResponse(noteService.findById(id, ownerId));
    }

    @Operation(summary = "Update a note", description = "Updates a note belonging to the authenticated user.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Note updated",
            content = @Content(schema = @Schema(implementation = NoteResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid note data"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "404", description = "Note not found")
    })
    @PutMapping("/{id}")
    public NoteResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody NoteRequest request,
            Authentication authentication) {
        UUID ownerId = UUID.fromString(authentication.getName());
        return toResponse(noteService.update(
            id, request.key(), request.value(), ownerId));
    }

    @Operation(summary = "Delete a note", description = "Deletes a note belonging to the authenticated user.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Note deleted"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "404", description = "Note not found")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id, Authentication authentication) {
        UUID ownerId = UUID.fromString(authentication.getName());
        noteService.delete(id, ownerId);
    }

    private NoteResponse toResponse(NoteEntity note) {
        return new NoteResponse(
            note.getId(),
            note.getNoteKey(),
            note.getValue(),
            note.getCreatedAt(),
            note.getUpdatedAt()
        );
    }
}
