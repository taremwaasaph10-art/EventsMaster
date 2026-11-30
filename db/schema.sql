-- EventMasterDZ database schema (MySQL / MariaDB, XAMPP)
-- Run with:  mysql -u root < db/schema.sql
-- WARNING: drops and recreates every EventMasterDZ table.

CREATE DATABASE IF NOT EXISTS eventmasterdz
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE eventmasterdz;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notifications, payments, tickets, reservations, events, venues, categories, users;
SET FOREIGN_KEY_CHECKS = 1;

-- Module 1: users (administrators, organizers, participants)
CREATE TABLE users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password      VARCHAR(100) NOT NULL,              -- stored as plain text (educational project)
    phone         VARCHAR(20),
    role          ENUM('ADMIN','ORGANIZER','PARTICIPANT') NOT NULL DEFAULT 'PARTICIPANT',
    status        ENUM('ACTIVE','DISABLED') NOT NULL DEFAULT 'ACTIVE',
    api_token     VARCHAR(64) UNIQUE,              -- session token for the mobile app
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- Module 3: categories
CREATE TABLE categories (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(60) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB;

-- Module 7: venues (sites)
CREATE TABLE venues (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    name     VARCHAR(120) NOT NULL,
    address  VARCHAR(255) NOT NULL,
    city     VARCHAR(80)  NOT NULL,
    capacity INT NOT NULL,
    CONSTRAINT chk_venue_capacity CHECK (capacity > 0)
) ENGINE=InnoDB;

-- Module 2: events
CREATE TABLE events (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    title            VARCHAR(150) NOT NULL,
    description      TEXT,
    image_path       VARCHAR(255),
    category_id      INT NOT NULL,
    venue_id         INT NOT NULL,
    organizer_id     INT NOT NULL,
    start_at         DATETIME NOT NULL,
    end_at           DATETIME NOT NULL,
    max_participants INT NOT NULL,
    price            DECIMAL(10,2) NOT NULL DEFAULT 0.00,   -- per seat, in DZD
    status           ENUM('DRAFT','PUBLISHED','CANCELLED','COMPLETED') NOT NULL DEFAULT 'PUBLISHED',
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_event_category  FOREIGN KEY (category_id)  REFERENCES categories(id),
    CONSTRAINT fk_event_venue     FOREIGN KEY (venue_id)     REFERENCES venues(id),
    CONSTRAINT fk_event_organizer FOREIGN KEY (organizer_id) REFERENCES users(id),
    CONSTRAINT chk_event_dates    CHECK (end_at > start_at),
    CONSTRAINT chk_event_max      CHECK (max_participants > 0),
    CONSTRAINT chk_event_price    CHECK (price >= 0),
    INDEX idx_events_start (start_at),
    INDEX idx_events_venue_time (venue_id, start_at, end_at)
) ENGINE=InnoDB;

-- Module 4: reservations
CREATE TABLE reservations (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    user_id      INT NOT NULL,
    event_id     INT NOT NULL,
    seats        INT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,                   -- seats x event price at booking time
    status       ENUM('PENDING','CONFIRMED','DECLINED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_res_user  FOREIGN KEY (user_id)  REFERENCES users(id),
    CONSTRAINT fk_res_event FOREIGN KEY (event_id) REFERENCES events(id),
    CONSTRAINT chk_res_seats CHECK (seats > 0),
    INDEX idx_res_event_status (event_id, status)
) ENGINE=InnoDB;

-- Module 5: tickets (one per reserved seat)
CREATE TABLE tickets (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id INT NOT NULL,
    ticket_code    VARCHAR(40) NOT NULL UNIQUE,
    status         ENUM('VALID','USED','CANCELLED') NOT NULL DEFAULT 'VALID',
    issued_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    used_at        DATETIME,
    CONSTRAINT fk_ticket_res FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Module 6: payments (simulated)
CREATE TABLE payments (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id INT NOT NULL,
    amount         DECIMAL(10,2) NOT NULL,
    method         ENUM('CASH','CARD','CCP','BARIDIMOB') NOT NULL,
    status         ENUM('PENDING','PAID','FAILED','REFUNDED') NOT NULL DEFAULT 'PENDING',
    paid_at        DATETIME,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pay_res FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    INDEX idx_pay_status_date (status, paid_at)
) ENGINE=InnoDB;

-- Notifications shown in the web and mobile apps
CREATE TABLE notifications (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    user_id    INT NOT NULL,
    title      VARCHAR(120) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    is_read    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notif_user_read (user_id, is_read)
) ENGINE=InnoDB;
