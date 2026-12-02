package com.floodsim.model;

/**
 * Represents the 5-level flood severity classification based on simulated water depth (in meters).
 */
public enum FloodSeverity {
    SAFE("Safe", 0.0),
    LOW_RISK("Low Risk", 0.50),
    MODERATE_RISK("Moderate Risk", 1.20),
    HIGH_RISK("High Risk", 2.20),
    CRITICAL("Critical", Double.MAX_VALUE);

    private final String label;
    private final double maxDepthMeters;

    FloodSeverity(String label, double maxDepthMeters) {
        this.label = label;
        this.maxDepthMeters = maxDepthMeters;
    }

    public String getLabel() {
        return label;
    }

    public double getMaxDepthMeters() {
        return maxDepthMeters;
    }

    /**
     * Classifies flood severity deterministically from local water depth in meters.
     *
     * @param waterDepthMeters depth of water above ground/surface (>= 0)
     * @return matching FloodSeverity level
     */
    public static FloodSeverity fromWaterDepth(double waterDepthMeters) {
        if (waterDepthMeters <= 0.001) {
            return SAFE;
        } else if (waterDepthMeters <= LOW_RISK.maxDepthMeters) {
            return LOW_RISK;
        } else if (waterDepthMeters <= MODERATE_RISK.maxDepthMeters) {
            return MODERATE_RISK;
        } else if (waterDepthMeters <= HIGH_RISK.maxDepthMeters) {
            return HIGH_RISK;
        } else {
            return CRITICAL;
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
