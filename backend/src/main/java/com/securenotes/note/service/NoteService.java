package com.securenotes.note.service;

import com.securenotes.common.exception.ResourceNotFoundException;
import com.securenotes.note.entity.NoteEntity;
import com.securenotes.note.repository.NoteRepository;
import com.securenotes.user.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final UserService userService;

    public NoteService(NoteRepository noteRepository, UserService userService) {
        this.noteRepository = noteRepository;
        this.userService = userService;
    }

    @Transactional
    public NoteEntity create(String key, String value, UUID ownerId) {
        var owner = userService.findById(ownerId);
        return noteRepository.save(new NoteEntity(key, value, owner));
    }

    @Transactional(readOnly = true)
    public Page<NoteEntity> findAll(UUID ownerId, Pageable pageable) {
        return noteRepository.findAllByOwnerId(ownerId, pageable);
    }

    @Transactional(readOnly = true)
    public NoteEntity findById(UUID id, UUID ownerId) {
        return noteRepository.findByIdAndOwnerId(id, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Note not found"));
    }

    @Transactional
    public NoteEntity update(UUID id, String key, String value, UUID ownerId) {
        NoteEntity note = findById(id, ownerId);
        note.update(key, value);
        return noteRepository.save(note);
    }

    @Transactional
    public void delete(UUID id, UUID ownerId) {
        NoteEntity note = findById(id, ownerId);
        noteRepository.delete(note);
    }
}
