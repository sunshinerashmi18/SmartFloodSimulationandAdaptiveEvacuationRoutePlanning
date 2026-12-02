# Smart Flood Simulation and Adaptive Evacuation Route Planning

An educational **Java 17+ / Java Swing / AWT Graphics2D** desktop application demonstrating Object-Oriented Programming (OOP) principles through a deterministic flood simulation and adaptive evacuation route planner inspired by the **Chikkodi–Sadalga region, Belagavi district, Karnataka, India**.

> **Educational Disclaimer:**  
> This software is an **academic simulation and decision-support prototype**. All map coordinates, elevations, road lengths, bridge safety levels, and shelter capacities in `data/locations.csv` and `data/roads.csv` are **illustrative/simulated data** inspired by flood-prone settlements in the Upper Krishna basin. It is **not** an official emergency navigation system and does **not** reflect live real-world flood conditions. The application runs **100% offline** with no external libraries or database dependencies.

---

## Project Structure

```text
SmartFloodSimulationandAdaptiveEvacuationRoutePlanning/
├── data/
│   ├── locations.csv                # 25 schematic locations (7 residential, 4 shelters, 3 hospitals, 11 junctions)
│   └── roads.csv                    # 42 road connections (36 roads + 6 bridges)
├── docs/
│   └── ProjectReport.md             # Full OOP semester project report + viva guide
├── out/                             # Compiled .class output directory
├── src/com/floodsim/
│   ├── Main.java                    # Application entry point
│   ├── model/                       # Domain model (Floodable, EmergencyFacility, Location, Shelter, Hospital, Road, Bridge...)
│   ├── network/                     # RoadNetwork graph (adjacency list & infrastructure queries)
│   ├── simulation/                  # Deterministic FloodModel & FloodSimulation
│   ├── routing/                     # RouteStrategy, DijkstraRoutePlanner, AStarRoutePlanner, RoutePlanner, EvacuationManager
│   ├── data/                        # DataManager (CSV loader/saver) & SimulationReport (TXT/CSV generator)
│   ├── gui/                         # Swing Dashboard, MapPanel (Graphics2D), SheltersPanel, ReportsPanel, AboutPanel, MainFrame
│   └── test/                        # Automated scenario & validation test suite (SimulationScenarioTests)
└── README.md
```

---

## Prerequisites

- **Java Development Kit (JDK) 17 or later** (Verified on Java 21.0.10 LTS)
- Works completely offline on Windows, Linux, or macOS.

---

## How to Compile and Run

Open a terminal in the project root directory (`SmartFloodSimulationandAdaptiveEvacuationRoutePlanning`):

### 1. Compile all Java source files
```powershell
javac -d out src/com/floodsim/model/*.java src/com/floodsim/network/*.java src/com/floodsim/data/*.java src/com/floodsim/simulation/*.java src/com/floodsim/routing/*.java src/com/floodsim/gui/*.java src/com/floodsim/test/*.java src/com/floodsim/Main.java
```

### 2. Launch the Desktop Application
```powershell
java -cp out com.floodsim.Main
```

### 3. Run the Automated Test Suite (Tests 1–6 + Validation)
```powershell
java -cp out com.floodsim.test.SimulationScenarioTests
```

---

## Key Features

1. **Deterministic Flood Simulation**:
   - Adjust rainfall intensity (`0–250 mm/hr`), initial river water level (`0–12 m`), severity scenario, and duration (`1–48 hrs`).
   - Controls: **Start Simulation**, **Pause**, **Reset**, **Advance Flood (+0.5m)**, and **Live River Override** slider.
   - Deterministic water depth calculation classifies every entity into `Safe`, `Low Risk`, `Moderate Risk`, `High Risk`, or `Critical`.
2. **Interactive Custom Flood Map (`Graphics2D`)**:
   - Visualizes schematic river channels, flood zones, safe/flooded/closed roads, bridges (`BR`), residential zones, hospitals, shelters, start point, and the active evacuation path with directional arrows.
   - Hover over nodes for live elevation/depth tooltips; click any node to select start location or target shelter.
3. **Adaptive Evacuation Route Planning (Dijkstra & A\*)**:
   - Computes safest routes avoiding all `CLOSED` roads and unsafe bridges, preferring dry roads over partially flooded caution segments.
   - **Adaptive Replanning**: Automatically detects when rising floodwater compromises an active route or target shelter, emits emergency warnings, and recalculates an alternative route or safer shelter.
4. **Shelter & Report Management**:
   - Track shelter capacity, occupancy, available space, and flood safety; simulate full/closed shelters.
   - Generate and export detailed simulation reports as `.txt` or `.csv`.
