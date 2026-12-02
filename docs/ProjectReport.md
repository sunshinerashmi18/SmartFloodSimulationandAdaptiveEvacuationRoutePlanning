# Semester Project Report
## Smart Flood Simulation and Adaptive Evacuation Route Planning
**Demonstration Region:** Chikkodi–Sadalga Region, Belagavi District, Karnataka, India  
**Language & Platform:** Java 21 (Java 17+ compatible), Java Swing & AWT Graphics2D (Offline Desktop Application)

---

## 1. Problem Statement & Background

Seasonal monsoon floods in the Upper Krishna basin—including low-lying settlements around **Sadalga** and **Chikkodi** in Belagavi district, Karnataka (referenced as a background context in the *Karnataka State Flood Risk Management Action Plan*, `https://revenue.karnataka.gov.in/uploads/media_to_upload1712739726.pdf`)—can rapidly submerge causeways, close river bridges, isolate riverside habitations, and render static evacuation plans unsafe.

A static "shortest distance" map is insufficient during a flood because road safety changes dynamically as water rises. This project builds an **educational simulation and decision-support prototype** in pure Java to model rising floodwater deterministically and continuously adapt evacuation routes to safe, available shelters.

> **Important Data & Scope Disclaimer:**  
> All coordinates, elevations, road lengths, bridge safety thresholds, and shelter capacities stored in `data/locations.csv` and `data/roads.csv` are **illustrative simulated data** created for academic learning. This application does **not** represent verified government GIS surveys, live river telemetry, or an official emergency navigation system.

---

## 2. Project Objectives

1. Model a schematic road network inspired by Chikkodi–Sadalga using CSV datasets (`25` locations, `42` road/bridge segments, `4` shelters, `3` hospitals, `7` residential areas, `11` junctions).
2. Implement a **deterministic** flood simulation engine driven by rainfall intensity, initial river water level, severity multiplier, and time.
3. Classify flood impact into five severity levels: `Safe`, `Low Risk`, `Moderate Risk`, `High Risk`, and `Critical`.
4. Build an interactive Java Swing & AWT `Graphics2D` disaster-management dashboard.
5. Implement **Dijkstra's algorithm** (and optional **A\* search**) to compute safe evacuation routes that strictly exclude closed roads and unsafe bridges.
6. Implement **adaptive route replanning** whenever flood levels change or a selected shelter becomes flooded/full/unreachable.
7. Demonstrate all core **Object-Oriented Programming (OOP)** principles cleanly in beginner-friendly Java code.

---

## 3. System Architecture

```mermaid
flowchart LR
    CSV["data/locations.csv & roads.csv"] --> DM["DataManager"]
    DM --> RN["RoadNetwork (Graph)"]
    FS["FloodSimulation"] --> FM["FloodModel"]
    FM --> RN
    EM["EvacuationManager"] --> RP["RoutePlanner"]
    RP --> RS["RouteStrategy (Dijkstra / A*)"]
    EM --> RN
    GUI["MainFrame (Swing UI & MapPanel)"] --> FS
    GUI --> EM
    GUI --> SR["SimulationReport (.txt / .csv)"]
```

### Package Organization
- `com.floodsim.model` — Core domain entities, enums, and interfaces (`Floodable`, `EmergencyFacility`, `Location`, `ResidentialArea`, `Shelter`, `Hospital`, `RoadJunction`, `Road`, `Bridge`, `FloodSeverity`, `RoadStatus`, `LocationType`).
- `com.floodsim.network` — `RoadNetwork` adjacency-list graph and infrastructure status queries.
- `com.floodsim.simulation` — `FloodModel` deterministic hydraulics & `FloodSimulation` time/step controller.
- `com.floodsim.routing` — `RouteStrategy`, `DijkstraRoutePlanner`, `AStarRoutePlanner`, `RoutePlanner`, `EvacuationRoute`, `EvacuationManager`.
- `com.floodsim.data` — `DataManager` (validated CSV parsing & file saving) and `SimulationReport`.
- `com.floodsim.gui` — `Theme`, `MapPanel`, `DashboardPanel`, `SimulationControlPanel`, `EvacuationControlPanel`, `SheltersPanel`, `ReportsPanel`, `AboutPanel`, `MainFrame`.
- `com.floodsim.test` — `SimulationScenarioTests` automated test suite.

---

## 4. Object-Oriented Programming Concepts Demonstrated

1. **Encapsulation**:
   - All model fields (e.g., `Location.elevationMeters`, `Shelter.capacity`, `Shelter.currentOccupancy`, `Road.distanceKm`, `FloodSimulation.rainfallMmPerHr`) are `private` and accessed via validated getters/setters that throw `IllegalArgumentException` on invalid values (negative elevation, negative distance, occupancy > capacity, rainfall outside `0–250 mm/hr`).
2. **Inheritance**:
   - `Location` is extended by `ResidentialArea`, `Shelter`, `Hospital`, and `RoadJunction`.
   - `Road` is extended by `Bridge`, inheriting distance, speed, and routing weight logic while adding `riverName` and `bridgeSafetyWaterLevel`.
3. **Abstraction**:
   - `abstract class Location` defines abstract methods `getLocationType()` and `getRoleDescription()` implemented differently by each subclass.
   - Interfaces `Floodable`, `EmergencyFacility`, and `RouteStrategy` define clean contracts independent of concrete implementations.
4. **Polymorphism**:
   - **Method Overriding & Dynamic Dispatch**: `Bridge.updateFloodStatus(double)` overrides `Road.updateFloodStatus(double)` to enforce strict river-level bridge closure thresholds. `FloodModel.applyFloodLevel(...)` treats every `Location` and `Road` uniformly as `Floodable`.
   - **Strategy Polymorphism**: `RoutePlanner` holds a `RouteStrategy` reference and dispatches `findRoute(...)` polymorphically to either `DijkstraRoutePlanner` or `AStarRoutePlanner`.
5. **Composition**:
   - `RoadNetwork` *has-a* collection of `Location` and `Road` objects.
   - `FloodSimulation` *has-a* `RoadNetwork` and `FloodModel`.
   - `EvacuationManager` *has-a* `RoadNetwork` and `RoutePlanner`.

---

## 5. Flood Simulation & Classification Logic

### Deterministic Water Level Formula
For initial river level $H_0$ (meters), rainfall $R$ (mm/hr), scenario multiplier $M$, and elapsed time $t$ (hours):
$$H(t) = \min\left(12.0,\; H_0 + \frac{R}{120.0} \times M \times t\right)$$

Local floodwater depth at any entity with elevation $E$ is:
$$\text{depth} = \max(0.0,\; H(t) - E)$$

### Severity Thresholds (`FloodSeverity`)
| Water Depth (m) | Classification | Visual Indicator |
|---|---|---|
| `0.00 m` | Safe | Green |
| `0.01 m – 0.50 m` | Low Risk | Blue |
| `0.51 m – 1.20 m` | Moderate Risk | Orange |
| `1.21 m – 2.20 m` | High Risk | Red |
| `> 2.20 m` | Critical | Dark Maroon |

### Road vs Bridge Safety Rules
- **Normal Road (`Road`)**: `SAFE` if depth $\le 0.001\text{ m}$; `FLOODED` (passable with caution at 45% speed + risk penalty) if $0 < \text{depth} \le \text{threshold}$; `CLOSED` if $\text{depth} > \text{threshold}$.
- **Bridge (`Bridge`)**: Immediately `CLOSED` whenever $H(t) > \text{bridgeSafetyWaterLevel}$ OR deck depth exceeds threshold; `FLOODED` (caution) when river approaches within `0.6 m` of bridge safety limit.

---

## 6. Routing Algorithms & Worked Small Example

### Dijkstra's Algorithm (`DijkstraRoutePlanner`)
Each available road edge has a composite routing weight combining travel time (minutes) and flood-risk penalty:
$$w(e) = \frac{\text{distanceKm}}{\text{effectiveSpeedKmh}} \times 60 + \text{riskPenalty}$$
Any road with `status == CLOSED` is skipped (`weight = +∞`), guaranteeing closed roads/bridges are never recommended.

#### Small Worked Example
Suppose we want to evacuate from **A (Start)** to **D (Shelter)**:
- `A -> B` (`2.0 km`, `60 km/h`, Safe) $\Rightarrow w = 2.0\text{ min}$
- `B -> D` (`2.0 km`, `60 km/h`, Safe) $\Rightarrow w = 2.0\text{ min}$
- `A -> C` (`1.5 km`, `60 km/h`, Safe) $\Rightarrow w = 1.5\text{ min}$
- `C -> D` (`3.0 km`, `60 km/h`, Safe) $\Rightarrow w = 3.0\text{ min}$

1. Start at `A`: `cost[A] = 0`. Neighbors: `cost[B] = 2.0`, `cost[C] = 1.5`.
2. Pop minimum `C (1.5)`: relax `C -> D` $\Rightarrow$ `cost[D] = 1.5 + 3.0 = 4.5`.
3. Pop minimum `B (2.0)`: relax `B -> D` $\Rightarrow$ `2.0 + 2.0 = 4.0 < 4.5`, so `cost[D]` updates to `4.0` via `A -> B -> D`!
4. Now suppose floodwater closes bridge `B -> D`: Dijkstra skips `B -> D` and automatically selects `A -> C -> D` (`4.5 min`).

### Adaptive Replanning (`EvacuationManager.evaluateAndReplanOnFloodChange`)
1. Whenever river level changes, `FloodModel` updates all locations, roads, and bridges.
2. `EvacuationManager` checks `activeRoute.isSafeNow()` (every road open + destination shelter safe & not full).
3. If the route or shelter became unsafe, it emits a warning (`"Current evacuation route is no longer safe."`), recalculates using `RoutePlanner`, switches shelter if needed, or triggers `"No safe route is currently available."` if isolated.

---

## 7. Testing & Observed Results

Executed via `com.floodsim.test.SimulationScenarioTests` (`39` assertions passed, `0` failed):

| Test Case | Scenario | Observed Result |
|---|---|---|
| **TEST 1** | Normal rainfall (`20 mm/hr`, `4 hrs`, `3.03m`) | `0` closed roads, `SAFE`, route `L01 -> J01 -> S01` calculated. |
| **TEST 2** | Moderate flood (`4.6m`) | `4` low-lying roads closed; route to `S02` adapts via `L01 -> J05 -> J08 -> L05 -> J09 -> H02 -> S02`. |
| **TEST 3** | Severe flood (`5.8m`) | Bridge `B01` closes, bridge closure warning emitted, route auto-reroutes via `L01 -> J05 -> J08 -> S04`. |
| **TEST 4** | Selected shelter `S04` floods (`6.3m`) | `S04` marked unsafe; system switches to `Chikkodi Polytechnic Shelter (S02)`. |
| **TEST 5** | Extreme flood (`7.2m`) | All outgoing roads from `L01` closed; emergency warning `"No safe route is currently available"` shown. |
| **TEST 6** | Simulation Reset | River resets to `2.50m`, closed roads return to `0`, initial route `L01 -> J01 -> S01` restored. |
| **Validation & A\*** | Invalid rainfall/null start/full shelter/CSV errors/A* check | All invalid inputs handled gracefully; A* optimal cost (`17.67`) matches Dijkstra exactly. |

---

## 8. Limitations & Future Enhancements

### Current Limitations
- Uses schematic 2D coordinates and illustrative elevations rather than real DEM (Digital Elevation Model) GIS tiles.
- Assumes uniform regional river level rather than hydrodynamic 2D shallow-water wave equations.
- Does not model vehicle traffic congestion between multiple simultaneous evacuating settlements.

### Future Enhancements
- Import real OpenStreetMap / GeoJSON road graphs and elevation rasters offline.
- Add multi-vehicle capacity-aware evacuation scheduling and shelter load balancing.
- Add simulation time-series charts (water level vs affected population over time).

---

## 9. Semester Evaluation & Viva Preparation Guide

1. **Why is `Location` an `abstract` class instead of a concrete class?**  
   Because a generic "Location" shouldn't exist on its own—every node on the map is specifically a `ResidentialArea`, `Shelter`, `Hospital`, or `RoadJunction`, each implementing `getLocationType()` and `getRoleDescription()`.
2. **Where is Polymorphism used in your code?**  
   - `Bridge` overrides `updateFloodStatus(double)` from `Road` to apply stricter river-level safety limits.
   - `FloodModel` calls `floodable.updateFloodStatus(...)` on `Location` and `Road` objects via the `Floodable` interface.
   - `RoutePlanner` uses the `RouteStrategy` interface to switch between `DijkstraRoutePlanner` and `AStarRoutePlanner` without changing caller code.
3. **How do you guarantee Dijkstra never recommends a closed road?**  
   `RoadNetwork.getAvailableConnectedRoads(loc)` filters out any road with `status == CLOSED`, and `Road.getRoutingWeight()` returns `Double.POSITIVE_INFINITY` for closed roads.
4. **Why does A\* return the same optimal route as Dijkstra here?**  
   Because A*'s straight-line heuristic divides Euclidean distance by the highest road speed (`65 km/h`), so it never overestimates the true travel cost (it is *admissible*).
5. **How does adaptive replanning detect when to reroute?**  
   On every simulation tick or slider change, `EvacuationManager.evaluateAndReplanOnFloodChange()` checks `activeRoute.isSafeNow()` and `shelter.isAvailable()`, then recomputes the route and compares segment IDs via `usesSamePath(...)` to emit clear warnings only when needed.
