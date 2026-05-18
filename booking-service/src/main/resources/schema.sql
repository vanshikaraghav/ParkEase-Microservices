-- Booking Service Schema
CREATE DATABASE IF NOT EXISTS parkease_bookings;
USE parkease_bookings;

CREATE TABLE IF NOT EXISTS bookings (
    booking_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    lot_id BIGINT NOT NULL,
    spot_id BIGINT NOT NULL,
    vehicle_plate VARCHAR(20) NOT NULL,
    vehicle_type ENUM('TWO_WHEELER','FOUR_WHEELER','HEAVY') NOT NULL,
    booking_type ENUM('PRE_BOOKING','WALK_IN') NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    check_in_time DATETIME,
    check_out_time DATETIME,
    status ENUM('RESERVED','ACTIVE','COMPLETED','CANCELLED') NOT NULL DEFAULT 'RESERVED',
    total_amount DECIMAL(10,2),
    price_per_hour DECIMAL(10,2),
    cancellation_reason VARCHAR(500),
    payment_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_lot_id (lot_id),
    INDEX idx_spot_id (spot_id),
    INDEX idx_status (status),
    INDEX idx_start_time (start_time)
);
