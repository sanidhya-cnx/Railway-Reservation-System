-- Database schema for the Railway Reservation System.
-- Representation decisions:
--   * Seats: trains track total_seats and available_seats; confirmed bookings store a 1-based seat_number (NULL when WAITING or CANCELLED).
--   * Booking status: stored as ENUM('CONFIRMED', 'WAITING', 'CANCELLED') matching BookingStatus.
--   * PNR: unique alphanumeric string up to 16 characters (e.g. PNR-XXXXXXXX).

USE railway_reservation;

CREATE TABLE IF NOT EXISTS trains (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    train_number VARCHAR(20) NOT NULL UNIQUE,
    train_name VARCHAR(100) NOT NULL,
    source_station VARCHAR(100) NOT NULL,
    destination_station VARCHAR(100) NOT NULL,
    total_seats INT NOT NULL,
    available_seats INT NOT NULL,
    fare DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_trains_total_seats CHECK (total_seats > 0),
    CONSTRAINT chk_trains_available_seats CHECK (available_seats >= 0 AND available_seats <= total_seats),
    CONSTRAINT chk_trains_fare CHECK (fare >= 0),
    INDEX idx_trains_route (source_station, destination_station)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS passengers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    gender VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_passengers_age CHECK (age > 0 AND age <= 150)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pnr VARCHAR(16) NOT NULL UNIQUE,
    train_id BIGINT NOT NULL,
    passenger_id BIGINT NOT NULL,
    seat_number INT NULL,
    status ENUM('CONFIRMED', 'WAITING', 'CANCELLED') NOT NULL,
    booked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bookings_train FOREIGN KEY (train_id) REFERENCES trains(id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_passenger FOREIGN KEY (passenger_id) REFERENCES passengers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_bookings_seat_number CHECK (seat_number IS NULL OR seat_number > 0),
    INDEX idx_bookings_train_status (train_id, status, booked_at),
    INDEX idx_bookings_passenger (passenger_id, booked_at)
) ENGINE=InnoDB;
