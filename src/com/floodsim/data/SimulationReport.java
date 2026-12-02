package com.floodsim.data;

import com.floodsim.model.Bridge;
import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;
import com.floodsim.routing.EvacuationRoute;
import com.floodsim.simulation.FloodSimulation;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Generates structured Text and CSV reports summarizing flood simulation state,
 * infrastructure impact, and adaptive evacuation route recommendations.
 */
public class SimulationReport {

    private final String generatedAt;
    private final String scenarioName;
    private final double initialRiverLevel;
    private final double rainfallIntensity;
    private final int durationHours;
    private final double elapsedHours;
    private final double finalRiverLevel;
    private final String overallSeverity;
    private final List<Road> floodedRoads;
    private final List<Road> closedRoads;
    private final List<Bridge> closedBridges;
    private final List<Location> affectedLocations;
    private final List<Shelter> availableShelters;
    private final EvacuationRoute activeRoute;
    private final Shelter selectedShelter;
    private final String algorithmUsed;

    public SimulationReport(
            FloodSimulation simulation,
            RoadNetwork network,
            EvacuationRoute activeRoute,
            Shelter selectedShelter,
            String algorithmUsed) {
        this.generatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        this.scenarioName = simulation.getSeverityScenario().getLabel();
        this.initialRiverLevel = simulation.getInitialRiverLevelMeters();
        this.rainfallIntensity = simulation.getRainfallMmPerHr();
        this.durationHours = simulation.getDurationHours();
        this.elapsedHours = simulation.getElapsedHours();
        this.finalRiverLevel = simulation.getCurrentRiverLevelMeters();
        this.overallSeverity = simulation.getCurrentSeverity().getLabel();
        this.floodedRoads = network.getFloodedPassableRoads();
        this.closedRoads = network.getClosedRoads();
        this.closedBridges = network.getClosedBridges();
        this.affectedLocations = network.getAffectedLocations();
        this.availableShelters = network.getAvailableShelters();
        this.activeRoute = activeRoute;
        this.selectedShelter = selectedShelter;
        this.algorithmUsed = algorithmUsed;
    }

    public String toTextReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================\n");
        sb.append("  SMART FLOOD SIMULATION & ADAPTIVE EVACUATION ROUTE REPORT\n");
        sb.append("  Region: Chikkodi-Sadalga (Belagavi District, Karnataka - Schematic)\n");
        sb.append("====================================================================\n");
        sb.append("Generated At          : ").append(generatedAt).append("\n");
        sb.append("Educational Notice    : Simulated prototype data for academic learning.\n");
        sb.append("                        Not an official emergency navigation system.\n\n");

        sb.append("1. SIMULATION SCENARIO & CONDITIONS\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("Severity Scenario     : %s%n", scenarioName));
        sb.append(String.format("Initial River Level   : %.2f m%n", initialRiverLevel));
        sb.append(String.format("Rainfall Intensity    : %.1f mm/hr%n", rainfallIntensity));
        sb.append(String.format("Configured Duration   : %d hours%n", durationHours));
        sb.append(String.format("Elapsed Sim Time      : %.1f hours%n", elapsedHours));
        sb.append(String.format("Final River Level     : %.2f m%n", finalRiverLevel));
        sb.append(String.format("Overall Flood Severity: %s%n%n", overallSeverity));

        sb.append("2. INFRASTRUCTURE & LOCATION IMPACT\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append(String.format("Available Shelters    : %d%n", availableShelters.size()));
        sb.append(String.format("Affected Locations    : %d%n", affectedLocations.size()));
        for (Location loc : affectedLocations) {
            sb.append(String.format("  - [%s] %s | Depth: %.2fm | Severity: %s%n",
                    loc.getId(), loc.getName(), loc.getCurrentWaterDepth(), loc.getFloodSeverity()));
        }

        sb.append(String.format("%nFlooded (Caution) Roads: %d%n", floodedRoads.size()));
        for (Road r : floodedRoads) {
            sb.append(String.format("  - [%s] %s | Depth: %.2fm | Risk: %.0f%%%n",
                    r.getId(), r.getName(), r.getCurrentWaterDepth(), r.getRiskValue()));
        }

        sb.append(String.format("%nClosed Roads          : %d%n", closedRoads.size()));
        for (Road r : closedRoads) {
            sb.append(String.format("  - [%s] %s (%s)%n",
                    r.getId(), r.getName(), r.isBridge() ? "BRIDGE" : "ROAD"));
        }

        sb.append(String.format("%nClosed Bridges        : %d%n", closedBridges.size()));
        for (Bridge b : closedBridges) {
            sb.append(String.format("  - [%s] %s | River: %s | Safety Threshold: %.2fm%n",
                    b.getId(), b.getName(), b.getRiverName(), b.getBridgeSafetyWaterLevel()));
        }

        sb.append("\n3. EVACUATION ROUTE RECOMMENDATION\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append("Routing Algorithm     : ").append(algorithmUsed).append("\n");
        if (selectedShelter != null) {
            sb.append("Target Shelter        : ").append(selectedShelter.getName())
              .append(" [").append(selectedShelter.getSafetyStatusLabel()).append("]\n");
        } else if (activeRoute != null && activeRoute.getDestination() instanceof Shelter s) {
            sb.append("Auto-Selected Shelter : ").append(s.getName())
              .append(" (Space: ").append(s.getAvailableSpace()).append(")\n");
        } else {
            sb.append("Target Shelter        : None\n");
        }

        if (activeRoute != null) {
            sb.append("Recommended Path      : ").append(activeRoute.getFormattedPathSummary()).append("\n");
            sb.append(String.format("Total Distance        : %.2f km%n", activeRoute.getTotalDistanceKm()));
            sb.append(String.format("Estimated Evac Time   : %.1f minutes%n", activeRoute.getEstimatedTimeMinutes()));
            sb.append(String.format("Road Segments         : %d%n", activeRoute.getSegmentCount()));
            sb.append("Turn-by-Turn Segments :\n");
            for (Road seg : activeRoute.getRoadSegments()) {
                sb.append(String.format("  * %s [%s] - %.2f km (%.1f min, %s)%n",
                        seg.getName(), seg.getStatus(), seg.getDistanceKm(),
                        seg.getEstimatedTravelTimeMinutes(), seg.isBridge() ? "Bridge" : "Road"));
            }
        } else {
            sb.append("Recommended Path      : NO SAFE ROUTE AVAILABLE\n");
            sb.append("Estimated Evac Time   : N/A\n");
        }
        sb.append("====================================================================\n");
        return sb.toString();
    }

    public String toCsvReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Section,Metric,Value\n");
        sb.append("Scenario,GeneratedAt,").append(escapeCsv(generatedAt)).append("\n");
        sb.append("Scenario,SeverityScenario,").append(escapeCsv(scenarioName)).append("\n");
        sb.append("Conditions,InitialRiverLevel_m,").append(String.format("%.2f", initialRiverLevel)).append("\n");
        sb.append("Conditions,RainfallIntensity_mm_hr,").append(String.format("%.1f", rainfallIntensity)).append("\n");
        sb.append("Conditions,Duration_hr,").append(durationHours).append("\n");
        sb.append("Conditions,Elapsed_hr,").append(String.format("%.1f", elapsedHours)).append("\n");
        sb.append("Conditions,FinalRiverLevel_m,").append(String.format("%.2f", finalRiverLevel)).append("\n");
        sb.append("Conditions,OverallSeverity,").append(escapeCsv(overallSeverity)).append("\n");
        sb.append("Impact,AffectedLocations,").append(affectedLocations.size()).append("\n");
        sb.append("Impact,FloodedRoads,").append(floodedRoads.size()).append("\n");
        sb.append("Impact,ClosedRoads,").append(closedRoads.size()).append("\n");
        sb.append("Impact,ClosedBridges,").append(closedBridges.size()).append("\n");
        sb.append("Impact,AvailableShelters,").append(availableShelters.size()).append("\n");
        sb.append("Evacuation,Algorithm,").append(escapeCsv(algorithmUsed)).append("\n");

        if (activeRoute != null) {
            sb.append("Evacuation,SelectedShelter,").append(escapeCsv(activeRoute.getDestination().getName())).append("\n");
            sb.append("Evacuation,Path,").append(escapeCsv(activeRoute.getFormattedPathSummary())).append("\n");
            sb.append("Evacuation,Distance_km,").append(String.format("%.2f", activeRoute.getTotalDistanceKm())).append("\n");
            sb.append("Evacuation,EstimatedTime_min,").append(String.format("%.1f", activeRoute.getEstimatedTimeMinutes())).append("\n");
            sb.append("Evacuation,Segments,").append(activeRoute.getSegmentCount()).append("\n");
        } else {
            sb.append("Evacuation,SelectedShelter,").append(selectedShelter != null ? escapeCsv(selectedShelter.getName()) : "None").append("\n");
            sb.append("Evacuation,Path,NO_SAFE_ROUTE_AVAILABLE\n");
            sb.append("Evacuation,Distance_km,N/A\n");
            sb.append("Evacuation,EstimatedTime_min,N/A\n");
            sb.append("Evacuation,Segments,0\n");
        }

        for (Location loc : affectedLocations) {
            sb.append("AffectedLocation,").append(escapeCsv(loc.getId() + " - " + loc.getName()))
              .append(",").append(escapeCsv(String.format("%.2fm (%s)", loc.getCurrentWaterDepth(), loc.getFloodSeverity())))
              .append("\n");
        }
        for (Road road : closedRoads) {
            sb.append("ClosedRoad,").append(escapeCsv(road.getId() + " - " + road.getName()))
              .append(",").append(road.isBridge() ? "Bridge Closed" : "Road Closed")
              .append("\n");
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
