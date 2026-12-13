-- =============================================
-- Tourism Route Optimizer - MySQL Schema
-- Run this BEFORE starting the Spring Boot app
-- =============================================

-- Step 1: Create and use the database
CREATE DATABASE IF NOT EXISTS tourism_db;
USE tourism_db;

-- =============================================
-- Table 1: locations
-- Represents nodes/vertices in the graph
-- =============================================
CREATE TABLE IF NOT EXISTS locations (
    id   INT          NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_location_name (name)
);

-- =============================================
-- Table 2: roads
-- Represents edges in the graph
-- traffic_level: 1=clear, 2=moderate, 3=heavy
-- =============================================
CREATE TABLE IF NOT EXISTS roads (
    id             INT    NOT NULL AUTO_INCREMENT,
    source_id      INT    NOT NULL,
    destination_id INT    NOT NULL,
    distance       INT    NOT NULL COMMENT 'Distance in km',
    traffic_level  INT    NOT NULL DEFAULT 1 COMMENT '1=clear,2=moderate,3=heavy',
    PRIMARY KEY (id),
    INDEX idx_source      (source_id),
    INDEX idx_destination (destination_id),
    CONSTRAINT fk_source      FOREIGN KEY (source_id)      REFERENCES locations(id) ON DELETE CASCADE,
    CONSTRAINT fk_destination FOREIGN KEY (destination_id) REFERENCES locations(id) ON DELETE CASCADE
);

-- =============================================
-- Table 3: vehicles (optional, for simulation)
-- =============================================
CREATE TABLE IF NOT EXISTS vehicles (
    id           INT         NOT NULL AUTO_INCREMENT,
    vehicle_type VARCHAR(50) NOT NULL COMMENT 'NORMAL or EMERGENCY',
    source_id    INT         NOT NULL,
    destination_id INT       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_v_source FOREIGN KEY (source_id)      REFERENCES locations(id),
    CONSTRAINT fk_v_dest   FOREIGN KEY (destination_id) REFERENCES locations(id)
);

-- =============================================
-- Sample Data: Locations (10 tourist spots)
-- =============================================
INSERT INTO locations (name) VALUES
('Gateway'),
('Museum'),
('Beach'),
('Fort'),
('Park'),
('Temple'),
('Market'),
('Hotel'),
('Airport'),
('Stadium');

-- =============================================
-- Sample Data: Roads (bidirectional edges)
-- traffic_level: 1=clear, 2=moderate, 3=heavy
-- effective_weight = distance * traffic_level
-- =============================================
INSERT INTO roads (source_id, destination_id, distance, traffic_level) VALUES
(1, 2,  5, 1),   -- Gateway  → Museum     (clear)
(2, 1,  5, 1),   -- Museum   → Gateway
(1, 3, 10, 2),   -- Gateway  → Beach      (moderate)
(3, 1, 10, 2),
(2, 4,  8, 1),   -- Museum   → Fort       (clear)
(4, 2,  8, 1),
(3, 4,  6, 3),   -- Beach    → Fort       (heavy)
(4, 3,  6, 3),
(4, 5,  7, 1),   -- Fort     → Park       (clear)
(5, 4,  7, 1),
(2, 6,  4, 2),   -- Museum   → Temple     (moderate)
(6, 2,  4, 2),
(6, 7,  3, 1),   -- Temple   → Market     (clear)
(7, 6,  3, 1),
(7, 8,  5, 2),   -- Market   → Hotel      (moderate)
(8, 7,  5, 2),
(8, 9, 15, 1),   -- Hotel    → Airport    (clear)
(9, 8, 15, 1),
(5, 10,  9, 2),  -- Park     → Stadium    (moderate)
(10, 5,  9, 2),
(1, 8,  12, 3),  -- Gateway  → Hotel      (heavy)
(8, 1,  12, 3),
(9, 10, 20, 1),  -- Airport  → Stadium    (clear)
(10, 9, 20, 1);

-- =============================================
-- Sample Data: Vehicles
-- =============================================
INSERT INTO vehicles (vehicle_type, source_id, destination_id) VALUES
('NORMAL',    1, 5),
('EMERGENCY', 1, 9),
('NORMAL',    3, 8);
