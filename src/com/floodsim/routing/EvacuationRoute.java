package com.floodsim.routing;

import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.model.Shelter;

import java.util.Collections;
import java.util.List;

/**
 * Represents a computed evacuation path containing ordered locations, road segments,
 * total distance, estimated travel time, and safety validation helpers.
 */
public class EvacuationRoute {

    private final Location start;
    private final Location destination;
    private final List<Location> locations;
    private final List<Road> roadSegments;
    private final double totalDistanceKm;
    private final double estimatedTimeMinutes;
    private final double totalRoutingCost;
    private final double maxSegmentRisk;
    private final String algorithmName;

    public EvacuationRoute(
            Location start,
            Location destination,
            List<Location> locations,
            List<Road> roadSegments,
            double totalDistanceKm,
            double estimatedTimeMinutes,
            double totalRoutingCost,
            double maxSegmentRisk,
            String algorithmName) {
        this.start = start;
        this.destination = destination;
        this.locations = Collections.unmodifiableList(locations);
        this.roadSegments = Collections.unmodifiableList(roadSegments);
        this.totalDistanceKm = totalDistanceKm;
        this.estimatedTimeMinutes = estimatedTimeMinutes;
        this.totalRoutingCost = totalRoutingCost;
        this.maxSegmentRisk = maxSegmentRisk;
        this.algorithmName = algorithmName;
    }

    /**
     * Checks whether every road segment in this route is still open and the destination shelter
     * (if applicable) is still safe and has space.
     */
    public boolean isSafeNow() {
        if (destination instanceof Shelter shelter && !shelter.isAvailable()) {
            return false;
        }
        for (Road road : roadSegments) {
            if (!road.isAvailable()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks whether any road on this route is currently partially flooded (caution).
     */
    public boolean hasFloodedCautionSegment() {
        for (Road road : roadSegments) {
            if (road.isFlooded() && road.isAvailable()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Compares whether another route uses the exact same sequence of road segment IDs.
     */
    public boolean usesSamePath(EvacuationRoute other) {
        if (other == null || roadSegments.size() != other.roadSegments.size()) {
            return false;
        }
        for (int i = 0; i < roadSegments.size(); i++) {
            if (!roadSegments.get(i).getId().equals(other.roadSegments.get(i).getId())) {
                return false;
            }
        }
        return true;
    }

    public Location getStart() {
        return start;
    }

    public Location getDestination() {
        return destination;
    }

    public List<Location> getLocations() {
        return locations;
    }

    public List<Road> getRoadSegments() {
        return roadSegments;
    }

    public int getSegmentCount() {
        return roadSegments.size();
    }

    public double getTotalDistanceKm() {
        return totalDistanceKm;
    }

    public double getEstimatedTimeMinutes() {
        return estimatedTimeMinutes;
    }

    public double getTotalRoutingCost() {
        return totalRoutingCost;
    }

    public double getMaxSegmentRisk() {
        return maxSegmentRisk;
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public String getFormattedPathSummary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < locations.size(); i++) {
            sb.append(locations.get(i).getId());
            if (i < locations.size() - 1) {
                sb.append(" -> ");
            }
        }
        return sb.toString();
    }
}
