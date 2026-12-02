package com.floodsim.simulation;

import com.floodsim.model.FloodSeverity;
import com.floodsim.model.Floodable;
import com.floodsim.model.Location;
import com.floodsim.model.ResidentialArea;
import com.floodsim.model.Road;
import com.floodsim.network.RoadNetwork;

/**
 * Deterministic hydraulic flood model.
 * Computes regional water level rise from rainfall intensity, severity multiplier, and elapsed time,
 * and updates all Floodable entities (Locations, Roads, Bridges) in the RoadNetwork.
 */
public class FloodModel {

    public static final double MIN_RAINFALL_MM_HR = 0.0;
    public static final double MAX_RAINFALL_MM_HR = 250.0;
    public static final double MIN_RIVER_LEVEL_M = 0.0;
    public static final double MAX_RIVER_LEVEL_M = 12.0;

    /**
     * Deterministic water level calculation:
     * waterLevel(t) = min(MAX_RIVER_LEVEL_M, initialLevel + (rainfall / 120.0) * severityMultiplier * elapsedHours)
     */
    public double calculateWaterLevel(
            double initialRiverLevel,
            double rainfallMmPerHr,
            double severityMultiplier,
            double elapsedHours) {
        validateRainfall(rainfallMmPerHr);
        validateRiverLevel(initialRiverLevel);
        if (severityMultiplier <= 0.0) {
            throw new IllegalArgumentException("Severity multiplier must be positive.");
        }
        if (elapsedHours < 0.0) {
            throw new IllegalArgumentException("Elapsed hours cannot be negative.");
        }

        double risePerHour = (rainfallMmPerHr / 120.0) * severityMultiplier;
        double computedLevel = initialRiverLevel + (risePerHour * elapsedHours);
        return Math.min(MAX_RIVER_LEVEL_M, computedLevel);
    }

    /**
     * Polymorphically updates every Location and Road/Bridge in the network.
     */
    public void applyFloodLevel(RoadNetwork network, double currentWaterLevel) {
        validateRiverLevel(currentWaterLevel);
        for (Location location : network.getAllLocations()) {
            updateEntity(location, currentWaterLevel);
        }
        for (Road road : network.getAllRoads()) {
            updateEntity(road, currentWaterLevel);
        }
    }

    private void updateEntity(Floodable floodable, double waterLevel) {
        floodable.updateFloodStatus(waterLevel);
    }

    /**
     * Determines overall regional flood severity based on the maximum water depth
     * observed across residential/vulnerable settlements.
     */
    public FloodSeverity classifyOverallSeverity(RoadNetwork network) {
        double maxResidentialDepth = 0.0;
        for (ResidentialArea area : network.getAllResidentialAreas()) {
            if (area.getCurrentWaterDepth() > maxResidentialDepth) {
                maxResidentialDepth = area.getCurrentWaterDepth();
            }
        }
        if (maxResidentialDepth <= 0.001) {
            // If no residential area is flooded yet, check if any road is flooded
            boolean anyRoadFlooded = false;
            for (Road road : network.getAllRoads()) {
                if (road.isFlooded()) {
                    anyRoadFlooded = true;
                    break;
                }
            }
            return anyRoadFlooded ? FloodSeverity.LOW_RISK : FloodSeverity.SAFE;
        }
        return FloodSeverity.fromWaterDepth(maxResidentialDepth);
    }

    public static void validateRainfall(double rainfallMmPerHr) {
        if (Double.isNaN(rainfallMmPerHr) || rainfallMmPerHr < MIN_RAINFALL_MM_HR || rainfallMmPerHr > MAX_RAINFALL_MM_HR) {
            throw new IllegalArgumentException(
                    String.format("Rainfall intensity must be between %.0f and %.0f mm/hr.",
                            MIN_RAINFALL_MM_HR, MAX_RAINFALL_MM_HR));
        }
    }

    public static void validateRiverLevel(double riverLevelMeters) {
        if (Double.isNaN(riverLevelMeters) || riverLevelMeters < MIN_RIVER_LEVEL_M || riverLevelMeters > MAX_RIVER_LEVEL_M) {
            throw new IllegalArgumentException(
                    String.format("River water level must be between %.1f and %.1f m.",
                            MIN_RIVER_LEVEL_M, MAX_RIVER_LEVEL_M));
        }
    }
}
