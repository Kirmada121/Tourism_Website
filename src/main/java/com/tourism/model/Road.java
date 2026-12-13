package com.tourism.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entity representing a road between two locations (graph EDGE).
 * Maps to the 'roads' table in MySQL.
 *
 * Effective weight = distance * traffic_level
 *   traffic_level 1 = clear      → weight = distance * 1
 *   traffic_level 2 = moderate   → weight = distance * 2
 *   traffic_level 3 = heavy      → weight = distance * 3
 */
@Entity
@Table(name = "roads")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Road {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "source_id", nullable = false)
    private Integer sourceId;

    @Column(name = "destination_id", nullable = false)
    private Integer destinationId;

    @Column(nullable = false)
    private Integer distance;

    /**
     * traffic_level:
     * 1 = Clear road      (no congestion)
     * 2 = Moderate traffic
     * 3 = Heavy congestion
     */
    @Column(name = "traffic_level", nullable = false)
    private Integer trafficLevel;

    /**
     * Calculates the effective weight for Dijkstra.
     * Emergency vehicles use base distance only (ignore traffic).
     */
    public int getEffectiveWeight(boolean isEmergency) {
        if (isEmergency) {
            return distance; // Emergency ignores traffic
        }
        return distance * trafficLevel; // Normal vehicle affected by traffic
    }
}
