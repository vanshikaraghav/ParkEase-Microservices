-- Parking Lot Service Schema
CREATE DATABASE IF NOT EXISTS parkease_lots;
USE parkease_lots;

CREATE TABLE IF NOT EXISTS parking_lots (
    lot_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    address VARCHAR(300) NOT NULL,
    city VARCHAR(100) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    total_spots INT NOT NULL,
    available_spots INT NOT NULL DEFAULT 0,
    manager_id BIGINT NOT NULL,
    is_open BOOLEAN NOT NULL DEFAULT FALSE,
    open_time TIME,
    close_time TIME,
    image_url VARCHAR(500),
    approval_status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500),
    description TEXT,
    price_per_hour DOUBLE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_city (city),
    INDEX idx_manager_id (manager_id),
    INDEX idx_approval_status (approval_status),
    INDEX idx_lat_lng (latitude, longitude)
);

-- Sample Data
INSERT INTO parking_lots (name, address, city, latitude, longitude, total_spots, available_spots, manager_id, is_open, open_time, close_time, price_per_hour, approval_status)
VALUES
('Central Park Parking', 'MG Road, Near Central Park', 'Pune', 18.5204, 73.8567, 100, 100, 2, TRUE, '06:00:00', '23:00:00', 50.0, 'APPROVED'),
('Station Square Parking', 'Near Pune Railway Station', 'Pune', 18.5300, 73.8742, 60, 60, 2, TRUE, '00:00:00', '23:59:00', 40.0, 'APPROVED'),
('Mall Road Parking', 'Phoenix Mall, Nagar Road', 'Pune', 18.5513, 73.9083, 200, 200, 2, TRUE, '08:00:00', '22:00:00', 60.0, 'APPROVED');
