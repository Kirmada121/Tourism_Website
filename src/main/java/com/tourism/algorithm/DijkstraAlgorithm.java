package com.tourism.algorithm;

import java.util.*;

/**
 * ============================================================
 * DIJKSTRA'S ALGORITHM IMPLEMENTATION
 * ============================================================
 *
 * PURPOSE:
 *   Finds the shortest path between two nodes in a weighted graph.
 *
 * HOW IT WORKS (Step by Step):
 *   1. Start at source node with distance = 0
 *   2. All other nodes start with distance = INFINITY
 *   3. Use a Priority Queue (Min-Heap) to always process
 *      the nearest unvisited node first
 *   4. For each node, check all its neighbors:
 *      newCost = current cost + edge weight
 *      If newCost < known cost → update and add to queue
 *   5. Track previous node to reconstruct path
 *   6. Stop when destination is reached
 *
 * HOW TRAFFIC AFFECTS WEIGHTS:
 *   edge weight = distance * traffic_level
 *   - traffic_level 1 (clear)    → weight = distance × 1
 *   - traffic_level 2 (moderate) → weight = distance × 2
 *   - traffic_level 3 (heavy)    → weight = distance × 3
 *
 *   Emergency vehicles: weight = distance (traffic ignored)
 *
 * TIME COMPLEXITY:  O((V + E) log V)
 * SPACE COMPLEXITY: O(V)
 *   V = number of locations, E = number of roads
 * ============================================================
 */
public class DijkstraAlgorithm {

    /**
     * Inner class representing a node in the Priority Queue.
     * Implements Comparable so the Min-Heap sorts by distance.
     */
    public static class GraphNode implements Comparable<GraphNode> {
        public final int locationId;
        public final int cost;

        public GraphNode(int locationId, int cost) {
            this.locationId = locationId;
            this.cost = cost;
        }

        /**
         * Min-Heap: smaller cost = higher priority
         */
        @Override
        public int compareTo(GraphNode other) {
            return Integer.compare(this.cost, other.cost);
        }
    }

    /**
     * Runs Dijkstra's algorithm on the given adjacency list graph.
     *
     * @param graph     Adjacency list: Map<nodeId, List<[neighborId, weight]>>
     * @param sourceId  Starting node ID
     * @param destId    Target node ID
     * @return          Map with keys "distances" and "previous" for path reconstruction
     */
    public Map<String, Object> runDijkstra(
            Map<Integer, List<int[]>> graph,
            int sourceId,
            int destId) {

        // dist[node] = shortest known distance from source to node
        Map<Integer, Integer> dist = new HashMap<>();

        // prev[node] = which node we came from on the shortest path
        Map<Integer, Integer> prev = new HashMap<>();

        // Initialize all distances to INFINITY
        for (Integer node : graph.keySet()) {
            dist.put(node, Integer.MAX_VALUE);
        }

        // Source distance = 0
        dist.put(sourceId, 0);

        // Priority Queue (Min-Heap) — processes nearest node first
        PriorityQueue<GraphNode> pq = new PriorityQueue<>();
        pq.offer(new GraphNode(sourceId, 0));

        // Set of visited/finalized nodes
        Set<Integer> visited = new HashSet<>();

        // ── MAIN DIJKSTRA LOOP ──────────────────────────────────
        while (!pq.isEmpty()) {

            // Step 1: Pick node with smallest known distance
            GraphNode current = pq.poll();
            int currId   = current.locationId;
            int currCost = current.cost;

            // Skip if already finalized
            if (visited.contains(currId)) continue;
            visited.add(currId);

            // Early exit: we reached destination
            if (currId == destId) break;

            // Step 2: Explore all neighbors of current node
            List<int[]> neighbors = graph.getOrDefault(currId, new ArrayList<>());

            for (int[] edge : neighbors) {
                int neighborId   = edge[0];
                int edgeWeight   = edge[1];

                // Step 3: Relaxation — check if this path is shorter
                if (!visited.contains(neighborId)) {
                    int newCost = currCost + edgeWeight;

                    if (newCost < dist.getOrDefault(neighborId, Integer.MAX_VALUE)) {
                        dist.put(neighborId, newCost);
                        prev.put(neighborId, currId);  // Track path
                        pq.offer(new GraphNode(neighborId, newCost));
                    }
                }
            }
        }
        // ── END DIJKSTRA LOOP ───────────────────────────────────

        Map<String, Object> result = new HashMap<>();
        result.put("distances", dist);
        result.put("previous",  prev);
        return result;
    }

    /**
     * Reconstructs the path from source to destination
     * using the "previous" map built during Dijkstra.
     *
     * Example: prev = {Park→Fort, Fort→Museum, Museum→Gateway}
     * Path from Gateway to Park: Gateway → Museum → Fort → Park
     *
     * @param prev   Map of node → its predecessor on shortest path
     * @param destId Destination node ID
     * @return       Ordered list of node IDs from source to destination
     */
    public List<Integer> reconstructPath(Map<Integer, Integer> prev, int destId) {
        List<Integer> path = new LinkedList<>();
        Integer current = destId;

        // Walk backwards from destination to source
        while (current != null) {
            path.add(0, current); // Prepend to get correct order
            current = prev.get(current);
        }

        return path;
    }
}
