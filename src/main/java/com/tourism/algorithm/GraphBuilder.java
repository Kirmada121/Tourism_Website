package com.tourism.algorithm;

import com.tourism.model.Road;

import java.util.*;

/**
 * ============================================================
 * GRAPH BUILDER
 * ============================================================
 *
 * Converts the list of Road entities from the database
 * into an Adjacency List representation for Dijkstra.
 *
 * Adjacency List format:
 *   Map<locationId, List<[neighborId, effectiveWeight]>>
 *
 * Example:
 *   {
 *     1: [[2, 5], [3, 20]],   → Location 1 connects to 2 (cost 5) and 3 (cost 20)
 *     2: [[1, 5], [4, 8]],
 *     ...
 *   }
 *
 * HOW DATABASE INTEGRATES WITH GRAPH:
 *   1. Spring Boot loads all Road rows from MySQL via JPA
 *   2. Each Road has: sourceId, destinationId, distance, trafficLevel
 *   3. effectiveWeight = distance * trafficLevel (normal vehicle)
 *                      = distance               (emergency vehicle)
 *   4. This adjacency list is passed directly to DijkstraAlgorithm
 * ============================================================
 */
public class GraphBuilder {

    /**
     * Builds adjacency list from road list.
     *
     * @param roads       All roads from database
     * @param isEmergency Whether to use emergency weights
     * @return            Adjacency list graph
     */
    public static Map<Integer, List<int[]>> buildGraph(List<Road> roads, boolean isEmergency) {
        Map<Integer, List<int[]>> graph = new HashMap<>();

        for (Road road : roads) {
            int from   = road.getSourceId();
            int to     = road.getDestinationId();
            int weight = road.getEffectiveWeight(isEmergency);

            // Add forward edge
            graph.computeIfAbsent(from, k -> new ArrayList<>())
                 .add(new int[]{to, weight});

            // Ensure destination node exists in graph even if no outgoing edges
            graph.computeIfAbsent(to, k -> new ArrayList<>());
        }

        return graph;
    }
}
