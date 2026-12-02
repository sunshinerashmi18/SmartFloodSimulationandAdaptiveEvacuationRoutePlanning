package com.floodsim.model;

import java.util.Objects;

/**
 * Abstract base class representing a geographic node in the flood simulation road network.
 * Demonstrates Abstraction, Encapsulation, and Inheritance (superclass for Shelter, Hospital,
 * ResidentialArea, and RoadJunction).
 */
public abstract class Location implements Floodable {

    private final String id;
    private String name;
    private double x;
    private double y;
    private double elevationMeters;
    private double currentWaterDepth;
    private FloodSeverity floodSeverity;
    private String regionNote;

    protected Location(String id, String name, double x, double y, double elevationMeters, String regionNote) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Location ID cannot be null or blank.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name cannot be null or blank.");
        }
        if (elevationMeters < 0.0) {
            throw new IllegalArgumentException("Elevation cannot be negative: " + elevationMeters);
        }
        this.id = id.trim();
        this.name = name.trim();
        this.x = x;
        this.y = y;
        this.elevationMeters = elevationMeters;
        this.regionNote = (regionNote == null) ? "Simulated location" : regionNote.trim();
        this.currentWaterDepth = 0.0;
        this.floodSeverity = FloodSeverity.SAFE;
    }

    public abstract LocationType getLocationType();

    public abstract String getRoleDescription();

    /**
     * Deterministically updates flood water depth and severity based on the simulated regional river level.
     *
     * @param regionalWaterLevel simulated regional river level in meters
     */
    @Override
    public void updateFloodStatus(double regionalWaterLevel) {
        if (regionalWaterLevel < 0.0) {
            throw new IllegalArgumentException("Regional water level cannot be negative.");
        }
        this.currentWaterDepth = Math.max(0.0, regionalWaterLevel - this.elevationMeters);
        this.floodSeverity = FloodSeverity.fromWaterDepth(this.currentWaterDepth);
    }

    @Override
    public double getCurrentWaterDepth() {
        return currentWaterDepth;
    }

    @Override
    public FloodSeverity getFloodSeverity() {
        return floodSeverity;
    }

    @Override
    public boolean isFlooded() {
        return currentWaterDepth > 0.001;
    }

    @Override
    public boolean isSafe() {
        return floodSeverity == FloodSeverity.SAFE;
    }

    public boolean isLowLying() {
        return elevationMeters <= 5.5;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name cannot be blank.");
        }
        this.name = name.trim();
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getElevationMeters() {
        return elevationMeters;
    }

    public void setElevationMeters(double elevationMeters) {
        if (elevationMeters < 0.0) {
            throw new IllegalArgumentException("Elevation cannot be negative.");
        }
        this.elevationMeters = elevationMeters;
    }

    public String getRegionNote() {
        return regionNote;
    }

    public void setRegionNote(String regionNote) {
        this.regionNote = (regionNote == null) ? "" : regionNote.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Location other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " [" + id + "]";
    }
}
