package com.floodsim.data;

import com.floodsim.model.Bridge;
import com.floodsim.model.Hospital;
import com.floodsim.model.Location;
import com.floodsim.model.LocationType;
import com.floodsim.model.ResidentialArea;
import com.floodsim.model.Road;
import com.floodsim.model.RoadJunction;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles loading of schematic CSV datasets into RoadNetwork and exporting simulation reports.
 * Provides defensive validation against missing files and malformed CSV lines.
 */
public class DataManager {

    public static final String DEFAULT_LOCATIONS_CSV = "data/locations.csv";
    public static final String DEFAULT_ROADS_CSV = "data/roads.csv";

    public static class CsvLoadException extends Exception {
        public CsvLoadException(String message) {
            super(message);
        }

        public CsvLoadException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Loads both locations and roads CSV files into a new RoadNetwork instance.
     */
    public RoadNetwork loadNetwork(String locationsCsvPath, String roadsCsvPath) throws CsvLoadException {
        RoadNetwork network = new RoadNetwork();
        loadLocations(locationsCsvPath, network);
        loadRoads(roadsCsvPath, network);
        return network;
    }

    public void loadLocations(String csvPath, RoadNetwork network) throws CsvLoadException {
        File file = new File(csvPath);
        if (!file.exists() || !file.isFile()) {
            throw new CsvLoadException("Locations CSV file not found: " + file.getAbsolutePath());
        }

        int lineNumber = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                Location location = parseLocationLine(trimmed, lineNumber);
                network.addLocation(location);
            }
        } catch (IOException e) {
            throw new CsvLoadException("Failed to read locations CSV at " + csvPath + ": " + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new CsvLoadException("Invalid location record at line " + lineNumber + ": " + e.getMessage(), e);
        }

        if (network.getAllLocations().isEmpty()) {
            throw new CsvLoadException("Locations CSV contains no valid location records.");
        }
    }

    public void loadRoads(String csvPath, RoadNetwork network) throws CsvLoadException {
        File file = new File(csvPath);
        if (!file.exists() || !file.isFile()) {
            throw new CsvLoadException("Roads CSV file not found: " + file.getAbsolutePath());
        }

        int lineNumber = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                Road road = parseRoadLine(trimmed, lineNumber, network);
                network.addRoad(road);
            }
        } catch (IOException e) {
            throw new CsvLoadException("Failed to read roads CSV at " + csvPath + ": " + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new CsvLoadException("Invalid road record at line " + lineNumber + ": " + e.getMessage(), e);
        }

        if (network.getAllRoads().isEmpty()) {
            throw new CsvLoadException("Roads CSV contains no valid road records.");
        }
    }

    private Location parseLocationLine(String line, int lineNumber) throws CsvLoadException {
        String[] parts = line.split(",", -1);
        if (parts.length < 9) {
            throw new CsvLoadException("Line " + lineNumber + " in locations CSV has fewer than 9 columns.");
        }

        try {
            String id = parts[0].trim();
            LocationType type = LocationType.valueOf(parts[1].trim().toUpperCase());
            String name = parts[2].trim();
            double x = Double.parseDouble(parts[3].trim());
            double y = Double.parseDouble(parts[4].trim());
            double elevation = Double.parseDouble(parts[5].trim());
            String param1 = parts[6].trim();
            String param2 = parts[7].trim();
            String note = parts[8].trim();

            return switch (type) {
                case RESIDENTIAL -> {
                    int pop = param1.isEmpty() ? 1000 : Integer.parseInt(param1);
                    yield new ResidentialArea(id, name, x, y, elevation, pop, note);
                }
                case SHELTER -> {
                    int cap = Integer.parseInt(param1);
                    int occ = param2.isEmpty() ? 0 : Integer.parseInt(param2);
                    yield new Shelter(id, name, x, y, elevation, cap, occ, note);
                }
                case HOSPITAL -> {
                    int beds = param1.isEmpty() ? 20 : Integer.parseInt(param1);
                    String services = param2.isEmpty() ? "Emergency Care" : param2;
                    yield new Hospital(id, name, x, y, elevation, beds, services, note);
                }
                case JUNCTION -> new RoadJunction(id, name, x, y, elevation, note);
            };
        } catch (NumberFormatException e) {
            throw new CsvLoadException("Invalid number format at locations line " + lineNumber + ": " + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new CsvLoadException("Invalid value at locations line " + lineNumber + ": " + e.getMessage(), e);
        }
    }

    private Road parseRoadLine(String line, int lineNumber, RoadNetwork network) throws CsvLoadException {
        String[] parts = line.split(",", -1);
        if (parts.length < 11) {
            throw new CsvLoadException("Line " + lineNumber + " in roads CSV has fewer than 11 columns.");
        }

        try {
            String id = parts[0].trim();
            String name = parts[1].trim();
            String startId = parts[2].trim();
            String endId = parts[3].trim();
            double distanceKm = Double.parseDouble(parts[4].trim());
            double speedKmh = Double.parseDouble(parts[5].trim());
            double elevation = Double.parseDouble(parts[6].trim());
            double threshold = Double.parseDouble(parts[7].trim());
            boolean isBridge = Boolean.parseBoolean(parts[8].trim());
            String riverName = parts[9].trim();
            String bridgeSafetyStr = parts[10].trim();

            Location start = network.getLocation(startId);
            Location end = network.getLocation(endId);
            if (start == null) {
                throw new CsvLoadException("Line " + lineNumber + ": Unknown start location ID '" + startId + "'.");
            }
            if (end == null) {
                throw new CsvLoadException("Line " + lineNumber + ": Unknown end location ID '" + endId + "'.");
            }

            if (isBridge) {
                double safetyLevel = bridgeSafetyStr.isEmpty() ? (elevation + threshold) : Double.parseDouble(bridgeSafetyStr);
                return new Bridge(id, name, start, end, distanceKm, speedKmh, elevation, threshold, riverName, safetyLevel);
            } else {
                return new Road(id, name, start, end, distanceKm, speedKmh, elevation, threshold);
            }
        } catch (NumberFormatException e) {
            throw new CsvLoadException("Invalid number format at roads line " + lineNumber + ": " + e.getMessage(), e);
        }
    }

    /**
     * Saves text or CSV content cleanly to the target file path.
     */
    public void saveTextFile(File targetFile, String content) throws IOException {
        if (targetFile == null) {
            throw new IllegalArgumentException("Target file cannot be null.");
        }
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            writer.write(content);
        }
    }

    public List<String> validateNetworkIntegrity(RoadNetwork network) {
        List<String> issues = new ArrayList<>();
        if (network.getAllShelters().isEmpty()) {
            issues.add("No evacuation shelters found in dataset.");
        }
        if (network.getAllResidentialAreas().isEmpty()) {
            issues.add("No residential areas found in dataset.");
        }
        for (Location loc : network.getAllLocations()) {
            if (network.getConnectedRoads(loc).isEmpty()) {
                issues.add("Disconnected location: " + loc.getId());
            }
        }
        return issues;
    }
}
