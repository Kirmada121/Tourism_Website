package com.tourism.algorithm;

import com.tourism.model.Road;

import java.util.*;

/**
 * ============================================================
 * GREEDY TRAFFIC SIGNAL OPTIMIZATION
 * ============================================================
 *
 * PURPOSE:
 *   Assigns green signal time to roads based on traffic level.
 *   The road with the highest congestion gets the most green time.
 *
 * GREEDY STRATEGY:
 *   - Sort all incoming roads by traffic_level (descending)
 *   - Assign proportional green time: (trafficLevel / totalLevels) * 60 sec
 *   - Road with heaviest traffic gets priority
 *
 * This simulates a basic adaptive traffic signal controller.
 * ============================================================
 */
public class GreedyTrafficSignal {

    public static class SignalAllocation {
        public final int roadId;
        public final String roadLabel;
        public final int trafficLevel;
        public final int greenTimeSeconds;

        public SignalAllocation(int roadId, String roadLabel, int trafficLevel, int greenTimeSeconds) {
            this.roadId           = roadId;
            this.roadLabel        = roadLabel;
            this.trafficLevel     = trafficLevel;
            this.greenTimeSeconds = greenTimeSeconds;
        }
    }

    /**
     * Allocates green signal time to a list of roads at an intersection.
     *
     * @param roads  List of roads entering an intersection
     * @return       List of signal allocations sorted by priority
     */
    public List<SignalAllocation> allocateSignalTime(List<Road> roads,
                                                      Map<Integer, String> locationNames) {
        if (roads == null || roads.isEmpty()) return Collections.emptyList();

        int cycle = 60;
        int total = roads.stream().mapToInt(Road::getTrafficLevel).sum();
        List<Road> byRemainder = new ArrayList<>(roads);
        byRemainder.sort(Comparator.<Road>comparingInt(r -> -(r.getTrafficLevel() * cycle % total))
                .thenComparingInt(Road::getId));
        Map<Integer, Integer> seconds = new HashMap<>();
        int remaining = cycle;
        for (Road road : byRemainder) {
            int whole = road.getTrafficLevel() * cycle / total;
            seconds.put(road.getId(), whole);
            remaining -= whole;
        }
        for (int i = 0; i < remaining; i++) {
            seconds.merge(byRemainder.get(i).getId(), 1, Integer::sum);
        }
        List<Road> byPriority = new ArrayList<>(roads);
        byPriority.sort(Comparator.comparingInt(Road::getTrafficLevel).reversed().thenComparingInt(Road::getId));
        List<SignalAllocation> allocations = new ArrayList<>();
        for (Road road : byPriority) {
            int greenTime = seconds.get(road.getId());
            String from = locationNames.getOrDefault(road.getSourceId(), "Loc" + road.getSourceId());
            String to   = locationNames.getOrDefault(road.getDestinationId(), "Loc" + road.getDestinationId());
            String label = from + " → " + to;

            allocations.add(new SignalAllocation(
                    road.getId(), label, road.getTrafficLevel(), greenTime
            ));
        }

        return allocations;
    }
}
