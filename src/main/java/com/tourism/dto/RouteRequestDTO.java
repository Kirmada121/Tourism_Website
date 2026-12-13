package com.tourism.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO received from the frontend when requesting a route.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RouteRequestDTO {

    private String source;          // Source location name
    private String destination;     // Destination location name
    private String vehicleType;     // "NORMAL" or "EMERGENCY"
}
