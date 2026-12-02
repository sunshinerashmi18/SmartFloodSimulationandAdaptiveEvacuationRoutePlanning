package com.floodsim.model;

/**
 * Interface representing any entity in the simulation whose safety is affected by rising floodwater.
 * Demonstrates abstraction and polymorphism across locations, roads, and bridges.
 */
public interface Floodable {

    /**
     * Updates the flood depth and risk classification given the current simulated river water level.
     *
     * @param regionalWaterLevel simulated regional river water level in meters
     */
    void updateFloodStatus(double regionalWaterLevel);

    /**
     * @return current simulated floodwater depth above this entity's surface/ground (meters)
     */
    double getCurrentWaterDepth();

    /**
     * @return current flood severity level
     */
    FloodSeverity getFloodSeverity();

    /**
     * @return true if any floodwater has reached this entity
     */
    boolean isFlooded();

    /**
     * @return true if this entity remains safe for normal use
     */
    boolean isSafe();
}
