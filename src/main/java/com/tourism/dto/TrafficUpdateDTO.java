package com.tourism.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for updating traffic level on a road.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrafficUpdateDTO {
    private Integer roadId;
    private Integer trafficLevel; // 1, 2, or 3
}
