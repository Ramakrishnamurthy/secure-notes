package com.securenotes.note.repository;

import com.securenotes.note.entity.NoteEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NoteRepository extends JpaRepository<NoteEntity, UUID> {

    Page<NoteEntity> findAllByOwnerId(UUID ownerId, Pageable pageable);

    Optional<NoteEntity> findByIdAndOwnerId(UUID id, UUID ownerId);
}
