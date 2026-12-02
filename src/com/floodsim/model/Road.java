package com.floodsim.model;

import java.util.Objects;

/**
 * Represents a bidirectional road segment connecting two Locations in the road network.
 * Implements Floodable so flood simulation can update road water depth, risk, and passability.
 */
public class Road implements Floodable {

    private final String id;
    private String name;
    private final Location startLocation;
    private final Location endLocation;
    private double distanceKm;
    private double baseSpeedKmh;
    private double roadElevationMeters;
    private double floodThresholdMeters;
    private double currentWaterDepth;
    private double riskValue;
    private RoadStatus status;
    private FloodSeverity floodSeverity;

    public Road(
            String id,
            String name,
            Location startLocation,
            Location endLocation,
            double distanceKm,
            double baseSpeedKmh,
            double roadElevationMeters,
            double floodThresholdMeters) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Road ID cannot be blank.");
        }
        if (startLocation == null || endLocation == null) {
            throw new IllegalArgumentException("Road endpoints cannot be null.");
        }
        if (startLocation.equals(endLocation)) {
            throw new IllegalArgumentException("Road start and end locations cannot be identical.");
        }
        if (distanceKm <= 0.0) {
            throw new IllegalArgumentException("Road distance must be positive.");
        }
        if (baseSpeedKmh <= 0.0) {
            throw new IllegalArgumentException("Base speed must be positive.");
        }
        if (roadElevationMeters < 0.0) {
            throw new IllegalArgumentException("Road elevation cannot be negative.");
        }
        if (floodThresholdMeters <= 0.0) {
            throw new IllegalArgumentException("Flood threshold must be positive.");
        }

        this.id = id.trim();
        this.name = (name == null || name.isBlank()) ? id.trim() : name.trim();
        this.startLocation = startLocation;
        this.endLocation = endLocation;
        this.distanceKm = distanceKm;
        this.baseSpeedKmh = baseSpeedKmh;
        this.roadElevationMeters = roadElevationMeters;
        this.floodThresholdMeters = floodThresholdMeters;
        this.currentWaterDepth = 0.0;
        this.riskValue = 0.0;
        this.status = RoadStatus.SAFE;
        this.floodSeverity = FloodSeverity.SAFE;
    }

    /**
     * Updates water depth, risk score, severity, and RoadStatus based on regional river water level.
     * Subclasses such as Bridge override this method to apply stricter bridge safety thresholds.
     *
     * @param regionalWaterLevel simulated regional river water level in meters
     */
    @Override
    public void updateFloodStatus(double regionalWaterLevel) {
        if (regionalWaterLevel < 0.0) {
            throw new IllegalArgumentException("Regional water level cannot be negative.");
        }
        this.currentWaterDepth = Math.max(0.0, regionalWaterLevel - this.roadElevationMeters);
        this.floodSeverity = FloodSeverity.fromWaterDepth(this.currentWaterDepth);

        if (this.currentWaterDepth <= 0.001) {
            this.status = RoadStatus.SAFE;
            this.riskValue = 0.0;
        } else if (this.currentWaterDepth <= this.floodThresholdMeters) {
            this.status = RoadStatus.FLOODED;
            double ratio = this.currentWaterDepth / this.floodThresholdMeters;
            this.riskValue = Math.min(85.0, 20.0 + ratio * 65.0);
        } else {
            this.status = RoadStatus.CLOSED;
            this.riskValue = 100.0;
        }
    }

    public boolean isBridge() {
        return false;
    }

    public boolean isAvailable() {
        return status != RoadStatus.CLOSED;
    }

    @Override
    public double getCurrentWaterDepth() {
        return currentWaterDepth;
    }

    protected void setCurrentWaterDepth(double currentWaterDepth) {
        this.currentWaterDepth = Math.max(0.0, currentWaterDepth);
    }

    @Override
    public FloodSeverity getFloodSeverity() {
        return floodSeverity;
    }

    protected void setFloodSeverity(FloodSeverity floodSeverity) {
        this.floodSeverity = floodSeverity;
    }

    @Override
    public boolean isFlooded() {
        return currentWaterDepth > 0.001;
    }

    @Override
    public boolean isSafe() {
        return status == RoadStatus.SAFE;
    }

    /**
     * Effective travel speed drops significantly when a road is partially flooded.
     */
    public double getEffectiveSpeedKmh() {
        return switch (status) {
            case SAFE -> baseSpeedKmh;
            case FLOODED -> Math.max(8.0, baseSpeedKmh * 0.45);
            case CLOSED -> 0.0;
        };
    }

    /**
     * Estimated travel time in minutes for this road segment.
     */
    public double getEstimatedTravelTimeMinutes() {
        double speed = getEffectiveSpeedKmh();
        if (speed <= 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        return (distanceKm / speed) * 60.0;
    }

    /**
     * Composite routing weight used by Dijkstra/A*: combines travel time with a flood-risk penalty
     * so safe dry roads are strongly preferred over partially flooded roads.
     */
    public double getRoutingWeight() {
        if (status == RoadStatus.CLOSED) {
            return Double.POSITIVE_INFINITY;
        }
        double travelMinutes = getEstimatedTravelTimeMinutes();
        double riskPenalty = (status == RoadStatus.FLOODED) ? (riskValue * 0.25) : 0.0;
        return travelMinutes + riskPenalty;
    }

    public Location getOtherEnd(Location node) {
        if (startLocation.equals(node)) {
            return endLocation;
        }
        if (endLocation.equals(node)) {
            return startLocation;
        }
        throw new IllegalArgumentException("Location " + node.getId() + " is not an endpoint of road " + id);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
    }

    public Location getStartLocation() {
        return startLocation;
    }

    public Location getEndLocation() {
        return endLocation;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        if (distanceKm <= 0.0) {
            throw new IllegalArgumentException("Distance must be positive.");
        }
        this.distanceKm = distanceKm;
    }

    public double getBaseSpeedKmh() {
        return baseSpeedKmh;
    }

    public void setBaseSpeedKmh(double baseSpeedKmh) {
        if (baseSpeedKmh <= 0.0) {
            throw new IllegalArgumentException("Speed must be positive.");
        }
        this.baseSpeedKmh = baseSpeedKmh;
    }

    public double getRoadElevationMeters() {
        return roadElevationMeters;
    }

    public double getFloodThresholdMeters() {
        return floodThresholdMeters;
    }

    public double getRiskValue() {
        return riskValue;
    }

    protected void setRiskValue(double riskValue) {
        this.riskValue = Math.max(0.0, Math.min(100.0, riskValue));
    }

    public RoadStatus getStatus() {
        return status;
    }

    protected void setStatus(RoadStatus status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Road other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " (" + startLocation.getId() + " <-> " + endLocation.getId() + ")";
    }
}
