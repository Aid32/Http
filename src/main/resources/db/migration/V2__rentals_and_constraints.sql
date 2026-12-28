CREATE TABLE rentals (
                         id BIGSERIAL PRIMARY KEY,
                         member_id BIGINT NOT NULL REFERENCES members(id) ON DELETE RESTRICT,
                         equipment_id BIGINT NOT NULL REFERENCES equipment(id) ON DELETE RESTRICT,
                         rented_at TIMESTAMP NOT NULL DEFAULT now(),
                         returned_at TIMESTAMP,
                         CONSTRAINT uq_active_rental_equipment UNIQUE (equipment_id),
                         CONSTRAINT chk_rental_dates CHECK (returned_at IS NULL OR returned_at >= rented_at)
);

CREATE INDEX idx_rentals_member ON rentals(member_id);
CREATE INDEX idx_rentals_equipment ON rentals(equipment_id);

ALTER TABLE equipment DROP COLUMN rented_by;
ALTER TABLE equipment DROP COLUMN rented_until;