CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_code VARCHAR(50) NOT NULL,
    name VARCHAR(200) NOT NULL,
    venue VARCHAR(200) NOT NULL,
    category VARCHAR(30) NOT NULL,
    event_date_time DATETIME(6) NOT NULL,
    ticket_price DECIMAL(10, 2) NOT NULL,
    seats_available INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_events_event_code UNIQUE (event_code),
    CONSTRAINT chk_events_seats_non_negative CHECK (seats_available >= 0),
    CONSTRAINT chk_events_price_positive CHECK (ticket_price > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_events_event_date_time ON events (event_date_time);
CREATE INDEX idx_events_category ON events (category);

CREATE TABLE bookings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    number_of_tickets INT NOT NULL,
    total_price DECIMAL(12, 2) NOT NULL,
    booked_at DATETIME(6) NOT NULL,
    status VARCHAR(20) NOT NULL,
    cancelled_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_bookings_event FOREIGN KEY (event_id) REFERENCES events (id),
    CONSTRAINT chk_bookings_tickets_positive CHECK (number_of_tickets >= 1),
    CONSTRAINT chk_bookings_total_non_negative CHECK (total_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_bookings_user_id ON bookings (user_id);
CREATE INDEX idx_bookings_event_id ON bookings (event_id);
