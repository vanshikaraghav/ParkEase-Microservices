-- Spot Service Schema
CREATE DATABASE IF NOT EXISTS parkease_spots;
USE parkease_spots;

CREATE TABLE IF NOT EXISTS parking_spots (
    spot_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lot_id BIGINT NOT NULL,
    spot_number VARCHAR(20) NOT NULL,
    floor INT NOT NULL DEFAULT 0,
    spot_type ENUM('COMPACT','STANDARD','LARGE','MOTORBIKE','EV') NOT NULL,
    vehicle_type ENUM('TWO_WHEELER','FOUR_WHEELER','HEAVY') NOT NULL,
    status ENUM('AVAILABLE','RESERVED','OCCUPIED') NOT NULL DEFAULT 'AVAILABLE',
    is_handicapped BOOLEAN NOT NULL DEFAULT FALSE,
    is_ev_charging BOOLEAN NOT NULL DEFAULT FALSE,
    price_per_hour DOUBLE NOT NULL,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_lot_id (lot_id),
    INDEX idx_lot_status (lot_id, status),
    INDEX idx_lot_type (lot_id, spot_type),
    UNIQUE KEY uk_lot_spot_number (lot_id, spot_number)
);

-- Sample spots for lot 1 (Central Park Parking)
INSERT INTO parking_spots (lot_id, spot_number, floor, spot_type, vehicle_type, price_per_hour, is_ev_charging)
VALUES
(1, 'S-0-001', 0, 'STANDARD', 'FOUR_WHEELER', 50.0, FALSE),
(1, 'S-0-002', 0, 'STANDARD', 'FOUR_WHEELER', 50.0, FALSE),
(1, 'C-0-003', 0, 'COMPACT', 'FOUR_WHEELER', 40.0, FALSE),
(1, 'E-0-004', 0, 'EV', 'FOUR_WHEELER', 70.0, TRUE),
(1, 'M-0-005', 0, 'MOTORBIKE', 'TWO_WHEELER', 20.0, FALSE),
(1, 'S-1-006', 1, 'STANDARD', 'FOUR_WHEELER', 50.0, FALSE),
(1, 'L-1-007', 1, 'LARGE', 'HEAVY', 80.0, FALSE),
(1, 'E-1-008', 1, 'EV', 'FOUR_WHEELER', 70.0, TRUE);
