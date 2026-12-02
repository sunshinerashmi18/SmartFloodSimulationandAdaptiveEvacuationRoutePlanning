package com.floodsim.simulation;

import com.floodsim.model.Bridge;
import com.floodsim.model.FloodSeverity;
import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.model.RoadStatus;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates the flood simulation state over time, tracking inputs, progression,
 * and deterministic threshold-crossing alerts (e.g., newly closed bridges or flooded shelters).
 */
public class FloodSimulation {

    public enum SeverityScenario {
        NORMAL("Normal / Low", 0.8),
        MODERATE("Moderate Monsoon", 1.0),
        SEVERE("Severe Flood", 1.35),
        EXTREME("Extreme / Critical", 1.8);

        private final String label;
        private final double multiplier;

        SeverityScenario(String label, double multiplier) {
            this.label = label;
            this.multiplier = multiplier;
        }

        public String getLabel() {
            return label;
        }

        public double getMultiplier() {
            return multiplier;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final RoadNetwork network;
    private final FloodModel floodModel;

    private double rainfallMmPerHr;
    private double initialRiverLevelMeters;
    private double currentRiverLevelMeters;
    private double elapsedHours;
    private int durationHours;
    private SeverityScenario severityScenario;
    private boolean running;
    private boolean manualRiverOverride;

    public FloodSimulation(RoadNetwork network, FloodModel floodModel) {
        if (network == null || floodModel == null) {
            throw new IllegalArgumentException("RoadNetwork and FloodModel cannot be null.");
        }
        this.network = network;
        this.floodModel = floodModel;
        this.rainfallMmPerHr = 35.0;
        this.initialRiverLevelMeters = 2.5;
        this.currentRiverLevelMeters = 2.5;
        this.elapsedHours = 0.0;
        this.durationHours = 12;
        this.severityScenario = SeverityScenario.MODERATE;
        this.running = false;
        this.manualRiverOverride = false;
        this.floodModel.applyFloodLevel(network, currentRiverLevelMeters);
    }

    /**
     * Advances simulation by a deterministic time step (in hours) and returns any warning events triggered.
     */
    public List<String> stepTime(double deltaHours) {
        if (deltaHours <= 0.0) {
            return List.of();
        }
        if (elapsedHours >= durationHours) {
            running = false;
            return List.of();
        }

        double previousLevel = currentRiverLevelMeters;
        elapsedHours = Math.min(durationHours, elapsedHours + deltaHours);

        if (!manualRiverOverride) {
            currentRiverLevelMeters = floodModel.calculateWaterLevel(
                    initialRiverLevelMeters, rainfallMmPerHr, severityScenario.getMultiplier(), elapsedHours);
        } else {
            double rise = (rainfallMmPerHr / 120.0) * severityScenario.getMultiplier() * deltaHours;
            currentRiverLevelMeters = Math.min(FloodModel.MAX_RIVER_LEVEL_M, currentRiverLevelMeters + rise);
        }

        return applyAndCollectEvents(previousLevel);
    }

    /**
     * Manually advances the flood water level by a fixed increment (e.g. +0.4m) for step-by-step demonstration.
     */
    public List<String> advanceFloodLevel(double deltaMeters) {
        if (deltaMeters <= 0.0) {
            throw new IllegalArgumentException("Flood increment must be positive.");
        }
        double previousLevel = currentRiverLevelMeters;
        manualRiverOverride = true;
        currentRiverLevelMeters = Math.min(FloodModel.MAX_RIVER_LEVEL_M, currentRiverLevelMeters + deltaMeters);
        elapsedHours = Math.min(durationHours, elapsedHours + 0.5);
        return applyAndCollectEvents(previousLevel);
    }

    /**
     * Directly sets the current river level (for interactive slider testing) and returns triggered events.
     */
    public List<String> setCurrentRiverLevelDirect(double newLevelMeters) {
        FloodModel.validateRiverLevel(newLevelMeters);
        double previousLevel = currentRiverLevelMeters;
        manualRiverOverride = true;
        currentRiverLevelMeters = newLevelMeters;
        return applyAndCollectEvents(previousLevel);
    }

    /**
     * Resets the simulation back to initial conditions (t = 0, water = initialRiverLevelMeters).
     */
    public void reset() {
        this.running = false;
        this.elapsedHours = 0.0;
        this.manualRiverOverride = false;
        this.currentRiverLevelMeters = this.initialRiverLevelMeters;
        this.floodModel.applyFloodLevel(network, currentRiverLevelMeters);
    }

    private List<String> applyAndCollectEvents(double previousLevel) {
        Map<String, RoadStatus> oldRoadStatuses = new HashMap<>();
        for (Road r : network.getAllRoads()) {
            oldRoadStatuses.put(r.getId(), r.getStatus());
        }
        Map<String, Boolean> oldShelterSafety = new HashMap<>();
        for (Shelter s : network.getAllShelters()) {
            oldShelterSafety.put(s.getId(), !s.isFlooded());
        }

        floodModel.applyFloodLevel(network, currentRiverLevelMeters);

        List<String> events = new ArrayList<>();
        if (currentRiverLevelMeters - previousLevel >= 0.15) {
            events.add(String.format("Flood level increasing: river reached %.2fm.", currentRiverLevelMeters));
        }
        if (currentRiverLevelMeters >= FloodModel.MAX_RIVER_LEVEL_M) {
            events.add("WARNING: Maximum simulated river level (12.0m) reached.");
        }

        for (Road r : network.getAllRoads()) {
            RoadStatus before = oldRoadStatuses.get(r.getId());
            RoadStatus after = r.getStatus();
            if (before != after) {
                if (r instanceof Bridge bridge && after == RoadStatus.CLOSED) {
                    events.add("Bridge closed due to unsafe water level: " + bridge.getName());
                } else if (after == RoadStatus.CLOSED) {
                    events.add("Road closed due to flooding: " + r.getName());
                } else if (after == RoadStatus.FLOODED && before == RoadStatus.SAFE) {
                    events.add("Road partially flooded (caution): " + r.getName());
                }
            }
        }

        for (Shelter s : network.getAllShelters()) {
            boolean wasSafe = oldShelterSafety.getOrDefault(s.getId(), true);
            if (wasSafe && s.isFlooded()) {
                events.add("Shelter flooded and marked unsafe: " + s.getName());
            }
        }

        return events;
    }

    public FloodSeverity getCurrentSeverity() {
        return floodModel.classifyOverallSeverity(network);
    }

    public double getRainfallMmPerHr() {
        return rainfallMmPerHr;
    }

    public void setRainfallMmPerHr(double rainfallMmPerHr) {
        FloodModel.validateRainfall(rainfallMmPerHr);
        this.rainfallMmPerHr = rainfallMmPerHr;
    }

    public double getInitialRiverLevelMeters() {
        return initialRiverLevelMeters;
    }

    public void setInitialRiverLevelMeters(double initialRiverLevelMeters) {
        FloodModel.validateRiverLevel(initialRiverLevelMeters);
        this.initialRiverLevelMeters = initialRiverLevelMeters;
        if (elapsedHours == 0.0 && !manualRiverOverride) {
            this.currentRiverLevelMeters = initialRiverLevelMeters;
            this.floodModel.applyFloodLevel(network, currentRiverLevelMeters);
        }
    }

    public double getCurrentRiverLevelMeters() {
        return currentRiverLevelMeters;
    }

    public double getElapsedHours() {
        return elapsedHours;
    }

    public int getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(int durationHours) {
        if (durationHours < 1 || durationHours > 48) {
            throw new IllegalArgumentException("Simulation duration must be between 1 and 48 hours.");
        }
        this.durationHours = durationHours;
    }

    public SeverityScenario getSeverityScenario() {
        return severityScenario;
    }

    public void setSeverityScenario(SeverityScenario severityScenario) {
        if (severityScenario == null) {
            throw new IllegalArgumentException("Severity scenario cannot be null.");
        }
        this.severityScenario = severityScenario;
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    public boolean isCompleted() {
        return elapsedHours >= durationHours;
    }

    public RoadNetwork getNetwork() {
        return network;
    }

    public FloodModel getFloodModel() {
        return floodModel;
    }
}
