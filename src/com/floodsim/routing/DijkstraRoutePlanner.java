package com.floodsim.routing;

import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.network.RoadNetwork;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Implements Dijkstra's shortest-path algorithm for safe evacuation route planning.
 * Edge weights combine estimated travel time and flood-risk penalties, while strictly
 * excluding any CLOSED road or bridge.
 */
public class DijkstraRoutePlanner implements RouteStrategy {

    private static class NodeCost {
        final Location location;
        final double cost;

        NodeCost(Location location, double cost) {
            this.location = location;
            this.cost = cost;
        }
    }

    @Override
    public String getAlgorithmName() {
        return "Dijkstra's Algorithm";
    }

    @Override
    public EvacuationRoute findRoute(RoadNetwork network, Location start, Location destination) {
        if (network == null || start == null || destination == null) {
            return null;
        }
        if (start.equals(destination)) {
            return new EvacuationRoute(
                    start, destination, List.of(start), List.of(),
                    0.0, 0.0, 0.0, 0.0, getAlgorithmName());
        }

        Map<Location, Double> bestCost = new HashMap<>();
        Map<Location, Location> previousLocation = new HashMap<>();
        Map<Location, Road> previousRoad = new HashMap<>();
        Set<Location> settled = new HashSet<>();

        PriorityQueue<NodeCost> pq = new PriorityQueue<>(Comparator.comparingDouble(n -> n.cost));
        bestCost.put(start, 0.0);
        pq.add(new NodeCost(start, 0.0));

        while (!pq.isEmpty()) {
            NodeCost current = pq.poll();
            Location currentLoc = current.location;

            if (settled.contains(currentLoc)) {
                continue;
            }
            settled.add(currentLoc);

            if (currentLoc.equals(destination)) {
                break;
            }

            // Traverse only open/available roads (never CLOSED roads or closed bridges)
            for (Road road : network.getAvailableConnectedRoads(currentLoc)) {
                Location neighbor = road.getOtherEnd(currentLoc);
                if (settled.contains(neighbor)) {
                    continue;
                }

                double edgeWeight = road.getRoutingWeight();
                if (Double.isInfinite(edgeWeight)) {
                    continue;
                }

                double candidateCost = bestCost.get(currentLoc) + edgeWeight;
                if (candidateCost < bestCost.getOrDefault(neighbor, Double.POSITIVE_INFINITY)) {
                    bestCost.put(neighbor, candidateCost);
                    previousLocation.put(neighbor, currentLoc);
                    previousRoad.put(neighbor, road);
                    pq.add(new NodeCost(neighbor, candidateCost));
                }
            }
        }

        if (!previousLocation.containsKey(destination)) {
            return null;
        }

        return reconstructRoute(start, destination, previousLocation, previousRoad,
                bestCost.get(destination), getAlgorithmName());
    }

    protected static EvacuationRoute reconstructRoute(
            Location start,
            Location destination,
            Map<Location, Location> previousLocation,
            Map<Location, Road> previousRoad,
            double totalCost,
            String algorithmName) {
        List<Location> pathLocations = new ArrayList<>();
        List<Road> pathRoads = new ArrayList<>();

        Location step = destination;
        while (step != null) {
            pathLocations.add(step);
            Road road = previousRoad.get(step);
            if (road != null) {
                pathRoads.add(road);
            }
            step = previousLocation.get(step);
        }

        Collections.reverse(pathLocations);
        Collections.reverse(pathRoads);

        double totalDistanceKm = 0.0;
        double totalMinutes = 0.0;
        double maxRisk = 0.0;
        for (Road road : pathRoads) {
            totalDistanceKm += road.getDistanceKm();
            totalMinutes += road.getEstimatedTravelTimeMinutes();
            maxRisk = Math.max(maxRisk, road.getRiskValue());
        }

        return new EvacuationRoute(
                start,
                destination,
                pathLocations,
                pathRoads,
                totalDistanceKm,
                totalMinutes,
                totalCost,
                maxRisk,
                algorithmName);
    }
}
