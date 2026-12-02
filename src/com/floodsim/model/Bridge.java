package com.floodsim.model;

/**
 * Represents a river bridge extending Road with a bridge-specific structural flood safety threshold.
 * Demonstrates Inheritance and Polymorphism (overrides updateFloodStatus and isBridge).
 */
public class Bridge extends Road {

    private final String riverName;
    private final double bridgeSafetyWaterLevel;

    public Bridge(
            String id,
            String name,
            Location startLocation,
            Location endLocation,
            double distanceKm,
            double baseSpeedKmh,
            double roadElevationMeters,
            double floodThresholdMeters,
            String riverName,
            double bridgeSafetyWaterLevel) {
        super(id, name, startLocation, endLocation, distanceKm, baseSpeedKmh,
                roadElevationMeters, floodThresholdMeters);
        if (bridgeSafetyWaterLevel <= 0.0) {
            throw new IllegalArgumentException("Bridge safety water level must be positive.");
        }
        this.riverName = (riverName == null || riverName.isBlank()) ? "River Channel" : riverName.trim();
        this.bridgeSafetyWaterLevel = bridgeSafetyWaterLevel;
    }

    @Override
    public boolean isBridge() {
        return true;
    }

    /**
     * Bridges become unsafe and are closed immediately once the river water level exceeds
     * the bridge's structural safety threshold, even before deep water covers the deck.
     */
    @Override
    public void updateFloodStatus(double regionalWaterLevel) {
        if (regionalWaterLevel < 0.0) {
            throw new IllegalArgumentException("Regional water level cannot be negative.");
        }

        double depthOnDeck = Math.max(0.0, regionalWaterLevel - getRoadElevationMeters());
        setCurrentWaterDepth(depthOnDeck);

        if (regionalWaterLevel > bridgeSafetyWaterLevel || depthOnDeck > getFloodThresholdMeters()) {
            setStatus(RoadStatus.CLOSED);
            setRiskValue(100.0);
            setFloodSeverity(depthOnDeck > 0.0
                    ? FloodSeverity.fromWaterDepth(Math.max(depthOnDeck, 1.5))
                    : FloodSeverity.HIGH_RISK);
        } else if (regionalWaterLevel > bridgeSafetyWaterLevel - 0.6 || depthOnDeck > 0.001) {
            // Near-threshold river flow triggers caution status on the bridge
            setStatus(RoadStatus.FLOODED);
            setRiskValue(60.0);
            setFloodSeverity(depthOnDeck > 0.001
                    ? FloodSeverity.fromWaterDepth(depthOnDeck)
                    : FloodSeverity.LOW_RISK);
        } else {
            setStatus(RoadStatus.SAFE);
            setRiskValue(0.0);
            setFloodSeverity(FloodSeverity.SAFE);
        }
    }

    public String getRiverName() {
        return riverName;
    }

    public double getBridgeSafetyWaterLevel() {
        return bridgeSafetyWaterLevel;
    }
}
