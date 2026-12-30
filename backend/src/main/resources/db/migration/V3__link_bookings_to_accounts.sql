ALTER TABLE bookings
    ADD COLUMN account_id BIGINT NULL;

ALTER TABLE bookings
    ADD CONSTRAINT fk_bookings_account
    FOREIGN KEY (account_id) REFERENCES accounts (id);

CREATE INDEX idx_bookings_account_id ON bookings (account_id);
