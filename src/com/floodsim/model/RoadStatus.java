package com.floodsim.model;

/**
 * Operational passability status of a road or bridge segment during flood simulation.
 */
public enum RoadStatus {
    SAFE("Safe"),
    FLOODED("Flooded (Caution)"),
    CLOSED("Closed");

    private final String label;

    RoadStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
