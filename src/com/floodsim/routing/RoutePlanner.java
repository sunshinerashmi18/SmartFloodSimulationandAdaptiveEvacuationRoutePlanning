package com.floodsim.routing;

import com.floodsim.model.Location;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;

/**
 * Coordinates safe evacuation route calculations using a configurable RouteStrategy
 * (Dijkstra by default, or A*).
 */
public class RoutePlanner {

    private RouteStrategy strategy;

    public RoutePlanner() {
        this.strategy = new DijkstraRoutePlanner();
    }

    public RoutePlanner(RouteStrategy strategy) {
        setStrategy(strategy);
    }

    public RouteStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(RouteStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("RouteStrategy cannot be null.");
        }
        this.strategy = strategy;
    }

    /**
     * Finds a safe route from start to a specific Shelter if the shelter is currently available.
     */
    public EvacuationRoute findSafeRoute(RoadNetwork network, Location start, Shelter targetShelter) {
        if (network == null || start == null || targetShelter == null) {
            return null;
        }
        if (!targetShelter.isAvailable()) {
            return null;
        }
        return strategy.findRoute(network, start, targetShelter);
    }

    /**
     * Evaluates all available (non-flooded, non-full, open) shelters and returns the safest,
     * lowest-cost route to the nearest reachable safe shelter.
     */
    public EvacuationRoute findNearestSafeShelterRoute(RoadNetwork network, Location start) {
        if (network == null || start == null) {
            return null;
        }

        EvacuationRoute bestRoute = null;
        for (Shelter shelter : network.getAvailableShelters()) {
            EvacuationRoute candidate = strategy.findRoute(network, start, shelter);
            if (candidate != null) {
                if (bestRoute == null || candidate.getTotalRoutingCost() < bestRoute.getTotalRoutingCost()) {
                    bestRoute = candidate;
                }
            }
        }
        return bestRoute;
    }
}
