package com.floodsim.model;

/**
 * Represents a road intersection or highway checkpoint connecting road segments.
 */
public class RoadJunction extends Location {

    public RoadJunction(String id, String name, double x, double y, double elevationMeters, String regionNote) {
        super(id, name, x, y, elevationMeters, regionNote);
    }

    @Override
    public LocationType getLocationType() {
        return LocationType.JUNCTION;
    }

    @Override
    public String getRoleDescription() {
        return String.format("Road Junction (Elev. %.1fm) - %s", getElevationMeters(), getRegionNote());
    }
}
