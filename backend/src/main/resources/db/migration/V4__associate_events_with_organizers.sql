ALTER TABLE events
    ADD COLUMN organizer_id BIGINT NULL;

CREATE INDEX idx_events_organizer_id ON events (organizer_id);

ALTER TABLE events
    ADD CONSTRAINT fk_events_organizer
        FOREIGN KEY (organizer_id) REFERENCES accounts (id);
