package com.tourism.controller;

import com.tourism.algorithm.GreedyTrafficSignal;
import com.tourism.dto.RouteRequestDTO;
import com.tourism.dto.RouteResponseDTO;
import com.tourism.dto.TrafficUpdateDTO;
import com.tourism.model.Location;
import com.tourism.model.Road;
import com.tourism.service.TourismService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller — exposes all API endpoints.
 * The frontend HTML calls these endpoints via fetch().
 *
 * Base URL: http://localhost:8080/api
 */
@RestController
@RequestMapping("/api")
public class TourismController {

    @Autowired
    private TourismService tourismService;

    // ─────────────────────────────────────────────────────────
    // GET /api/locations
    // Returns all tourist locations (for dropdown menus)
    // ─────────────────────────────────────────────────────────
    @GetMapping("/locations")
    public ResponseEntity<List<Location>> getLocations() {
        return ResponseEntity.ok(tourismService.getAllLocations());
    }

    // ─────────────────────────────────────────────────────────
    // GET /api/roads
    // Returns all roads with traffic levels
    // ─────────────────────────────────────────────────────────
    @GetMapping("/roads")
    public ResponseEntity<List<Road>> getRoads() {
        return ResponseEntity.ok(tourismService.getAllRoads());
    }

    // ─────────────────────────────────────────────────────────
    // POST /api/route
    // Runs Dijkstra and returns shortest path
    //
    // Request body:
    // {
    //   "source": "Gateway",
    //   "destination": "Park",
    //   "vehicleType": "NORMAL"
    // }
    //
    // Response:
    // {
    //   "path": ["Gateway", "Museum", "Fort", "Park"],
    //   "totalCost": 20,
    //   "pathFound": true,
    //   "message": "Route found successfully!"
    // }
    // ─────────────────────────────────────────────────────────
    @PostMapping("/route")
    public ResponseEntity<RouteResponseDTO> getRoute(@RequestBody RouteRequestDTO request) {
        RouteResponseDTO response = tourismService.findShortestRoute(request);
        return response.isPathFound() ? ResponseEntity.ok(response) : ResponseEntity.unprocessableEntity().body(response);
    }

    // ─────────────────────────────────────────────────────────
    // PUT /api/traffic
    // Updates traffic level on a road (1=clear, 2=moderate, 3=heavy)
    //
    // Request body:
    // { "roadId": 3, "trafficLevel": 3 }
    // ─────────────────────────────────────────────────────────
    @PutMapping("/traffic")
    public ResponseEntity<Map<String, Object>> updateTraffic(@RequestBody TrafficUpdateDTO dto) {
        Map<String, Object> result = tourismService.updateTraffic(dto);
        return Boolean.TRUE.equals(result.get("success")) ? ResponseEntity.ok(result) : ResponseEntity.badRequest().body(result);
    }

    // ─────────────────────────────────────────────────────────
    // GET /api/signals
    // Returns greedy traffic signal optimization results
    // ─────────────────────────────────────────────────────────
    @GetMapping("/signals")
    public ResponseEntity<List<GreedyTrafficSignal.SignalAllocation>> getSignals() {
        return ResponseEntity.ok(tourismService.optimizeSignals());
    }

    // ─────────────────────────────────────────────────────────
    // POST /api/simulate
    // Runs one step of traffic simulation (randomly updates 3 roads)
    // ─────────────────────────────────────────────────────────
    @PostMapping("/simulate")
    public ResponseEntity<Map<String, Object>> simulate() {
        return ResponseEntity.ok(tourismService.runSimulation());
    }
}
