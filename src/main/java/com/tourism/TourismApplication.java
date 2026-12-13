package com.tourism;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Tourism Route Optimizer application.
 *
 * This application models a city as a weighted graph:
 *   - Nodes  = tourist locations (from MySQL)
 *   - Edges  = roads between locations (from MySQL)
 *   - Weights = distance * traffic_level (dynamic)
 *
 * Algorithms used:
 *   - Dijkstra's Algorithm (shortest path)
 *   - Greedy (traffic signal optimization)
 */
@SpringBootApplication
public class TourismApplication {

    public static void main(String[] args) {
        SpringApplication.run(TourismApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("  Tourism Route Optimizer is RUNNING");
        System.out.println("  Open: http://localhost:8080/index.html");
        System.out.println("========================================\n");
    }
}
