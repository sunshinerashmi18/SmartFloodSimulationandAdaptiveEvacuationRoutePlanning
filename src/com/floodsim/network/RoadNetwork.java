package com.floodsim.network;

import com.floodsim.model.Bridge;
import com.floodsim.model.Hospital;
import com.floodsim.model.Location;
import com.floodsim.model.ResidentialArea;
import com.floodsim.model.Road;
import com.floodsim.model.RoadStatus;
import com.floodsim.model.Shelter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Graph representation of the Chikkodi-Sadalga schematic road network.
 * Demonstrates Composition: RoadNetwork owns and manages Location vertices and Road/Bridge edges.
 */
public class RoadNetwork {

    private final Map<String, Location> locationsById;
    private final Map<String, Road> roadsById;
    private final Map<Location, List<Road>> adjacencyList;

    public RoadNetwork() {
        this.locationsById = new LinkedHashMap<>();
        this.roadsById = new LinkedHashMap<>();
        this.adjacencyList = new HashMap<>();
    }

    public void addLocation(Location location) {
        if (location == null) {
            throw new IllegalArgumentException("Location cannot be null.");
        }
        if (locationsById.containsKey(location.getId())) {
            throw new IllegalArgumentException("Duplicate location ID: " + location.getId());
        }
        locationsById.put(location.getId(), location);
        adjacencyList.put(location, new ArrayList<>());
    }

    public void addRoad(Road road) {
        if (road == null) {
            throw new IllegalArgumentException("Road cannot be null.");
        }
        if (roadsById.containsKey(road.getId())) {
            throw new IllegalArgumentException("Duplicate road ID: " + road.getId());
        }
        Location start = road.getStartLocation();
        Location end = road.getEndLocation();
        if (!locationsById.containsKey(start.getId()) || !locationsById.containsKey(end.getId())) {
            throw new IllegalArgumentException("Road endpoints must be added to the network first.");
        }
        roadsById.put(road.getId(), road);
        adjacencyList.get(start).add(road);
        adjacencyList.get(end).add(road);
    }

    public Location getLocation(String id) {
        return locationsById.get(id);
    }

    public Road getRoad(String id) {
        return roadsById.get(id);
    }

    public List<Location> getAllLocations() {
        return Collections.unmodifiableList(new ArrayList<>(locationsById.values()));
    }

    public List<Road> getAllRoads() {
        return Collections.unmodifiableList(new ArrayList<>(roadsById.values()));
    }

    public List<Road> getConnectedRoads(Location location) {
        List<Road> roads = adjacencyList.get(location);
        if (roads == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(roads);
    }

    public List<Road> getAvailableConnectedRoads(Location location) {
        List<Road> available = new ArrayList<>();
        for (Road road : getConnectedRoads(location)) {
            if (road.isAvailable()) {
                available.add(road);
            }
        }
        return available;
    }

    public List<Shelter> getAllShelters() {
        List<Shelter> shelters = new ArrayList<>();
        for (Location loc : locationsById.values()) {
            if (loc instanceof Shelter shelter) {
                shelters.add(shelter);
            }
        }
        return shelters;
    }

    public List<Shelter> getAvailableShelters() {
        List<Shelter> available = new ArrayList<>();
        for (Shelter shelter : getAllShelters()) {
            if (shelter.isAvailable()) {
                available.add(shelter);
            }
        }
        return available;
    }

    public List<Hospital> getAllHospitals() {
        List<Hospital> hospitals = new ArrayList<>();
        for (Location loc : locationsById.values()) {
            if (loc instanceof Hospital hospital) {
                hospitals.add(hospital);
            }
        }
        return hospitals;
    }

    public List<ResidentialArea> getAllResidentialAreas() {
        List<ResidentialArea> areas = new ArrayList<>();
        for (Location loc : locationsById.values()) {
            if (loc instanceof ResidentialArea area) {
                areas.add(area);
            }
        }
        return areas;
    }

    public List<Bridge> getAllBridges() {
        List<Bridge> bridges = new ArrayList<>();
        for (Road road : roadsById.values()) {
            if (road instanceof Bridge bridge) {
                bridges.add(bridge);
            }
        }
        return bridges;
    }

    public List<Road> getClosedRoads() {
        List<Road> closed = new ArrayList<>();
        for (Road road : roadsById.values()) {
            if (road.getStatus() == RoadStatus.CLOSED) {
                closed.add(road);
            }
        }
        return closed;
    }

    public List<Road> getFloodedPassableRoads() {
        List<Road> flooded = new ArrayList<>();
        for (Road road : roadsById.values()) {
            if (road.getStatus() == RoadStatus.FLOODED) {
                flooded.add(road);
            }
        }
        return flooded;
    }

    public List<Road> getSafeRoads() {
        List<Road> safe = new ArrayList<>();
        for (Road road : roadsById.values()) {
            if (road.getStatus() == RoadStatus.SAFE) {
                safe.add(road);
            }
        }
        return safe;
    }

    public List<Bridge> getClosedBridges() {
        List<Bridge> closed = new ArrayList<>();
        for (Bridge bridge : getAllBridges()) {
            if (bridge.getStatus() == RoadStatus.CLOSED) {
                closed.add(bridge);
            }
        }
        return closed;
    }

    public List<Location> getAffectedLocations() {
        List<Location> affected = new ArrayList<>();
        for (Location loc : locationsById.values()) {
            if (loc.isFlooded()) {
                affected.add(loc);
            }
        }
        return affected;
    }

    public void clear() {
        locationsById.clear();
        roadsById.clear();
        adjacencyList.clear();
    }
}
