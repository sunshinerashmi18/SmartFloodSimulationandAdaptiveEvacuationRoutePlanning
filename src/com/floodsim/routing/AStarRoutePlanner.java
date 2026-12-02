package com.floodsim.routing;

import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.network.RoadNetwork;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Optional A* route planner implementing RouteStrategy.
 * Uses an admissible straight-line heuristic (Euclidean canvas distance scaled conservatively)
 * to guide search toward the destination shelter while avoiding CLOSED roads.
 */
public class AStarRoutePlanner implements RouteStrategy {

    private static class AStarNode {
        final Location location;
        final double fScore;

        AStarNode(Location location, double fScore) {
            this.location = location;
            this.fScore = fScore;
        }
    }

    @Override
    public String getAlgorithmName() {
        return "A* Search Algorithm";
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

        Map<Location, Double> gScore = new HashMap<>();
        Map<Location, Location> previousLocation = new HashMap<>();
        Map<Location, Road> previousRoad = new HashMap<>();
        Set<Location> closedSet = new HashSet<>();

        PriorityQueue<AStarNode> openQueue = new PriorityQueue<>(Comparator.comparingDouble(n -> n.fScore));
        gScore.put(start, 0.0);
        openQueue.add(new AStarNode(start, heuristicMinutes(start, destination)));

        while (!openQueue.isEmpty()) {
            Location current = openQueue.poll().location;
            if (closedSet.contains(current)) {
                continue;
            }
            if (current.equals(destination)) {
                return DijkstraRoutePlanner.reconstructRoute(
                        start, destination, previousLocation, previousRoad,
                        gScore.get(destination), getAlgorithmName());
            }
            closedSet.add(current);

            for (Road road : network.getAvailableConnectedRoads(current)) {
                Location neighbor = road.getOtherEnd(current);
                if (closedSet.contains(neighbor)) {
                    continue;
                }

                double weight = road.getRoutingWeight();
                if (Double.isInfinite(weight)) {
                    continue;
                }

                double tentativeG = gScore.get(current) + weight;
                if (tentativeG < gScore.getOrDefault(neighbor, Double.POSITIVE_INFINITY)) {
                    gScore.put(neighbor, tentativeG);
                    previousLocation.put(neighbor, current);
                    previousRoad.put(neighbor, road);
                    double f = tentativeG + heuristicMinutes(neighbor, destination);
                    openQueue.add(new AStarNode(neighbor, f));
                }
            }
        }

        return null;
    }

    /**
     * Conservative admissible heuristic in minutes:
     * Canvas distance (~55 px per km minimum) divided by maximum network speed (65 km/h).
     */
    private double heuristicMinutes(Location a, Location b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double pixelDistance = Math.hypot(dx, dy);
        double conservativeKm = pixelDistance / 80.0;
        return (conservativeKm / 65.0) * 60.0;
    }
}
