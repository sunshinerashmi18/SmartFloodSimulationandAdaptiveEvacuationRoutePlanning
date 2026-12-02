package com.floodsim.routing;

import com.floodsim.model.Location;
import com.floodsim.network.RoadNetwork;

/**
 * Strategy interface for evacuation pathfinding algorithms (Dijkstra, A*).
 * Demonstrates Abstraction and Polymorphism via the Strategy design pattern.
 */
public interface RouteStrategy {

    String getAlgorithmName();

    /**
     * Computes the safest available route from start to destination, avoiding CLOSED roads.
     *
     * @param network     road network graph
     * @param start       starting location
     * @param destination target shelter or location
     * @return EvacuationRoute if reachable, or null if no safe path exists
     */
    EvacuationRoute findRoute(RoadNetwork network, Location start, Location destination);
}
