package com.tourism.service;

import com.tourism.algorithm.DijkstraAlgorithm;
import com.tourism.algorithm.GraphBuilder;
import com.tourism.algorithm.GreedyTrafficSignal;
import com.tourism.dto.RouteRequestDTO;
import com.tourism.dto.RouteResponseDTO;
import com.tourism.dto.TrafficUpdateDTO;
import com.tourism.model.Location;
import com.tourism.model.Road;
import com.tourism.repository.LocationRepository;
import com.tourism.repository.RoadRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Main service layer containing all business logic.
 * Connects the database (via repositories) with the DSA algorithms.
 */
@Service
public class TourismService {

    @Autowired
    private LocationRepository locationRepository;

    @Autowired
    private RoadRepository roadRepository;

    private final DijkstraAlgorithm dijkstra = new DijkstraAlgorithm();
    private final GreedyTrafficSignal greedy  = new GreedyTrafficSignal();

    // ─────────────────────────────────────────────────────────
    // 1. GET ALL LOCATIONS
    // ─────────────────────────────────────────────────────────
    public List<Location> getAllLocations() {
        return locationRepository.findAll();
    }

    // ─────────────────────────────────────────────────────────
    // 2. GET ALL ROADS
    // ─────────────────────────────────────────────────────────
    public List<Road> getAllRoads() {
        return roadRepository.findAll();
    }

    // ─────────────────────────────────────────────────────────
    // 3. FIND SHORTEST ROUTE (DIJKSTRA)
    // ─────────────────────────────────────────────────────────
    /**
     * Main route-finding method.
     *
     * Steps:
     *   1. Validate source and destination names
     *   2. Load all roads from MySQL
     *   3. Build adjacency list graph (GraphBuilder)
     *   4. Run Dijkstra's algorithm
     *   5. Reconstruct path using location names
     *   6. Return RouteResponseDTO to controller
     */
    @SuppressWarnings("unchecked")
    public RouteResponseDTO findShortestRoute(RouteRequestDTO request) {

        String sourceName = request.getSource() == null ? "" : request.getSource().trim();
        String destName = request.getDestination() == null ? "" : request.getDestination().trim();
        if (sourceName.isBlank() || destName.isBlank()) {
            return buildErrorResponse("Choose a starting point and a destination.");
        }
        String mode = request.getVehicleType();
        if (mode != null && !("NORMAL".equalsIgnoreCase(mode) || "EMERGENCY".equalsIgnoreCase(mode))) {
            return buildErrorResponse("Choose a supported routing mode.");
        }
        boolean isEmergency = "EMERGENCY".equalsIgnoreCase(request.getVehicleType());

        // ── Step 1: Validate locations ──────────────────────────
        Optional<Location> sourceOpt = locationRepository.findByName(sourceName);
        Optional<Location> destOpt   = locationRepository.findByName(destName);

        if (sourceOpt.isEmpty()) {
            return buildErrorResponse("Source location not found: " + sourceName);
        }
        if (destOpt.isEmpty()) {
            return buildErrorResponse("Destination location not found: " + destName);
        }

        int sourceId = sourceOpt.get().getId();
        int destId   = destOpt.get().getId();

        if (sourceId == destId) {
            return buildErrorResponse("Source and destination cannot be the same.");
        }

        // ── Step 2: Load roads from MySQL ───────────────────────
        List<Road> roads = roadRepository.findAll();

        if (roads.isEmpty()) {
            return buildErrorResponse("No roads found in database.");
        }

        // ── Step 3: Build graph (Adjacency List) ────────────────
        // This is where MySQL data becomes a graph in memory
        Map<Integer, List<int[]>> graph = GraphBuilder.buildGraph(roads, isEmergency);

        // ── Step 4: Run Dijkstra ─────────────────────────────────
        Map<String, Object> result = dijkstra.runDijkstra(graph, sourceId, destId);
        Map<Integer, Integer> distances = (Map<Integer, Integer>) result.get("distances");
        Map<Integer, Integer> prev      = (Map<Integer, Integer>) result.get("previous");

        // ── Step 5: Check if path exists ────────────────────────
        Integer totalCost = distances.get(destId);
        if (totalCost == null || totalCost == Integer.MAX_VALUE) {
            return buildErrorResponse("No path found between " + sourceName + " and " + destName);
        }

        // ── Step 6: Reconstruct path ────────────────────────────
        List<Integer> pathIds = dijkstra.reconstructPath(prev, destId);

        // Convert IDs → Location names
        Map<Integer, String> idToName = locationRepository.findAll().stream()
                .collect(Collectors.toMap(Location::getId, Location::getName));

        List<String> pathNames = pathIds.stream()
                .map(id -> idToName.getOrDefault(id, "Unknown"))
                .collect(Collectors.toList());

        // ── Step 7: Build response ───────────────────────────────
        RouteResponseDTO response = new RouteResponseDTO();
        response.setSource(sourceName);
        response.setDestination(destName);
        response.setPath(pathNames);
        int distanceKm = 0;
        for (int i = 1; i < pathIds.size(); i++) {
            int from = pathIds.get(i - 1), to = pathIds.get(i);
            distanceKm += roads.stream()
                    .filter(road -> road.getSourceId() == from && road.getDestinationId() == to)
                    .min(Comparator.comparingInt((Road road) -> road.getEffectiveWeight(isEmergency))
                            .thenComparingInt(Road::getDistance))
                    .orElseThrow().getDistance();
        }
        response.setDistanceKm(distanceKm);
        response.setTotalCost(totalCost);
        response.setVehicleType(isEmergency ? "EMERGENCY" : "NORMAL");
        response.setPathFound(true);
        response.setMessage("Route found successfully! " +
                (isEmergency ? "🚨 Emergency vehicle — traffic ignored." : ""));

        return response;
    }

    // ─────────────────────────────────────────────────────────
    // 4. UPDATE TRAFFIC LEVEL (Dynamic weight update)
    // ─────────────────────────────────────────────────────────
    public Map<String, Object> updateTraffic(TrafficUpdateDTO dto) {
        Map<String, Object> response = new HashMap<>();

        if (dto.getRoadId() == null || dto.getRoadId() < 1) {
            return Map.of("success", false, "message", "Choose a valid road.");
        }
        if (dto.getTrafficLevel() == null || dto.getTrafficLevel() < 1 || dto.getTrafficLevel() > 3) {
            response.put("success", false);
            response.put("message", "Traffic level must be 1, 2, or 3.");
            return response;
        }

        Optional<Road> roadOpt = roadRepository.findById(dto.getRoadId());
        if (roadOpt.isEmpty()) {
            response.put("success", false);
            response.put("message", "Road ID not found: " + dto.getRoadId());
            return response;
        }

        roadRepository.updateTrafficLevel(dto.getRoadId(), dto.getTrafficLevel());

        response.put("success", true);
        response.put("message", "Traffic updated. Road " + dto.getRoadId() +
                " → level " + dto.getTrafficLevel());
        return response;
    }

    // ─────────────────────────────────────────────────────────
    // 5. TRAFFIC SIGNAL OPTIMIZATION (Greedy)
    // ─────────────────────────────────────────────────────────
    public List<GreedyTrafficSignal.SignalAllocation> optimizeSignals() {
        List<Road> roads = roadRepository.findAll();

        Map<Integer, String> locationNames = locationRepository.findAll().stream()
                .collect(Collectors.toMap(Location::getId, Location::getName));

        return greedy.allocateSignalTime(roads, locationNames);
    }

    // ─────────────────────────────────────────────────────────
    // 6. TRAFFIC SIMULATION (updates random roads)
    // ─────────────────────────────────────────────────────────
    public Map<String, Object> runSimulation() {
        List<Road> roads = roadRepository.findAll();
        Random random = new Random();
        List<String> updates = new ArrayList<>();

        // Shuffle a copy so each selected road changes exactly once.
        List<Road> candidates = new ArrayList<>(roads);
        Collections.shuffle(candidates, random);
        for (Road road : candidates.subList(0, Math.min(3, candidates.size()))) {
            int newLevel = 1 + (road.getTrafficLevel() - 1 + 1 + random.nextInt(2)) % 3;
            roadRepository.updateTrafficLevel(road.getId(), newLevel);
            updates.add("Road " + road.getId() + " traffic → level " + newLevel);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Simulation step complete.");
        response.put("updates", updates);
        return response;
    }

    // ─────────────────────────────────────────────────────────
    // HELPER: Build error response
    // ─────────────────────────────────────────────────────────
    private RouteResponseDTO buildErrorResponse(String message) {
        RouteResponseDTO response = new RouteResponseDTO();
        response.setPathFound(false);
        response.setMessage(message);
        response.setPath(Collections.emptyList());
        return response;
    }
}
