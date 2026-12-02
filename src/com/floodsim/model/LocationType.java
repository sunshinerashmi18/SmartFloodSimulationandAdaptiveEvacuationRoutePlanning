package com.floodsim.model;

/**
 * Categories of schematic map nodes in the Chikkodi-Sadalga demonstration network.
 */
public enum LocationType {
    RESIDENTIAL("Residential Area"),
    SHELTER("Evacuation Shelter"),
    HOSPITAL("Hospital / Emergency Point"),
    JUNCTION("Road Junction");

    private final String displayName;

    LocationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
