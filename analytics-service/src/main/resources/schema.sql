-- Analytics Service Schema
CREATE DATABASE IF NOT EXISTS parkease_analytics;
USE parkease_analytics;

CREATE TABLE IF NOT EXISTS booking_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    lot_id BIGINT NOT NULL,
    spot_id BIGINT,
    event_type VARCHAR(50) NOT NULL,
    vehicle_plate VARCHAR(20),
    booking_type VARCHAR(20),
    amount DECIMAL(10,2),
    duration_minutes BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_lot_id (lot_id),
    INDEX idx_user_id (user_id),
    INDEX idx_event_type (event_type),
    INDEX idx_created_at (created_at)
);
