package com.tourism.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity representing a vehicle in the simulation.
 * Maps to the 'vehicles' table in MySQL.
 */
@Entity
@Table(name = "vehicles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "vehicle_type", nullable = false, length = 50)
    private String vehicleType; // "NORMAL" or "EMERGENCY"

    @Column(name = "source_id", nullable = false)
    private Integer sourceId;

    @Column(name = "destination_id", nullable = false)
    private Integer destinationId;

    public boolean isEmergency() {
        return "EMERGENCY".equalsIgnoreCase(vehicleType);
    }
}
