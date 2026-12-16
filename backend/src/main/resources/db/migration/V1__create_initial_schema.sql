CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE notes (
    id UUID PRIMARY KEY,
    note_key VARCHAR(255) NOT NULL,
    value TEXT NOT NULL,
    owner_id UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_notes_owner
        FOREIGN KEY (owner_id) REFERENCES app_users(id)
);

CREATE INDEX idx_notes_owner_id ON notes(owner_id);
