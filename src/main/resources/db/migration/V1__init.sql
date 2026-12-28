CREATE TABLE equipment (
                           id BIGSERIAL PRIMARY KEY,
                           name VARCHAR(255) NOT NULL,
                           type VARCHAR(255) NOT NULL,
                           status VARCHAR(32) NOT NULL,
                           rented_by BIGINT,
                           rented_until TIMESTAMP
);

CREATE TABLE members (
                         id BIGSERIAL PRIMARY KEY,
                         name VARCHAR(255) NOT NULL,
                         membership_type VARCHAR(32) NOT NULL
);