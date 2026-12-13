package com.tourism.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO returned to the frontend after running Dijkstra.
 * Contains the full path, total cost, and step details.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RouteResponseDTO {

    private String source;
    private String destination;
    private List<String> path;          // e.g. ["Gateway", "Museum", "Fort", "Park"]
    private int distanceKm;
    private int totalCost;              // Total effective weight
    private String vehicleType;         // NORMAL or EMERGENCY
    private String message;             // Success or error message
    private boolean pathFound;
}
