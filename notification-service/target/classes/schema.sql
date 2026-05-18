-- Notification Service Schema
CREATE DATABASE IF NOT EXISTS parkease_notifications;
USE parkease_notifications;

CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type ENUM('BOOKING_CREATED','BOOKING_CANCELLED','CHECK_IN','CHECK_OUT','PAYMENT','REMINDER','GENERAL') NOT NULL,
    subject VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    recipient_email VARCHAR(150),
    delivery_status ENUM('PENDING','SENT','FAILED') NOT NULL DEFAULT 'PENDING',
    failure_reason VARCHAR(500),
    reference_id BIGINT,
    reference_type VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_status (delivery_status)
);
