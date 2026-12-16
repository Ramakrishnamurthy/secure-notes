CREATE INDEX idx_notes_owner_created_id
ON notes(owner_id, created_at DESC, id DESC);
