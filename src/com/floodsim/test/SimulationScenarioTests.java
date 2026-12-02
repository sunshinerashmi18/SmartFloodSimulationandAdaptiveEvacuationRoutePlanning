package com.floodsim.test;

import com.floodsim.data.DataManager;
import com.floodsim.data.SimulationReport;
import com.floodsim.model.FloodSeverity;
import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.model.RoadStatus;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;
import com.floodsim.routing.AStarRoutePlanner;
import com.floodsim.routing.DijkstraRoutePlanner;
import com.floodsim.routing.EvacuationManager;
import com.floodsim.routing.EvacuationRoute;
import com.floodsim.routing.RoutePlanner;
import com.floodsim.simulation.FloodModel;
import com.floodsim.simulation.FloodSimulation;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

/**
 * Automated verification suite for the 6 required flood simulation scenarios
 * and input/CSV validation checks.
 */
public class SimulationScenarioTests {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("Running Smart Flood Simulation Scenario Tests...\n");

        test1NormalRainfall();
        test2ModerateFloodingAvoidsUnsafeRoads();
        test3SevereFloodingBridgeClosedReroutes();
        test4SelectedShelterFloodedSwitchesShelter();
        test5AllRoutesUnsafeEmergencyWarning();
        test6ResetRestoresInitialState();
        testValidationAndEdgeCases();
        testAStarMatchesDijkstraOptimality();
        testReportGenerationAndCsvErrors();

        System.out.println("\n==========================================");
        System.out.println("Tests Passed: " + passed + " | Tests Failed: " + failed);
        System.out.println("==========================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static RoadNetwork loadSampleNetwork() throws DataManager.CsvLoadException {
        DataManager dm = new DataManager();
        return dm.loadNetwork(DataManager.DEFAULT_LOCATIONS_CSV, DataManager.DEFAULT_ROADS_CSV);
    }

    private static void assertTrue(boolean condition, String message) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + message);
        } else {
            failed++;
            System.err.println("[FAIL] " + message);
        }
    }

    /**
     * TEST 1: Normal rainfall. Most roads are safe. Route calculated successfully.
     */
    private static void test1NormalRainfall() throws Exception {
        System.out.println("--- TEST 1: Normal Rainfall ---");
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        sim.setRainfallMmPerHr(20.0);
        sim.setInitialRiverLevelMeters(2.5);
        sim.setSeverityScenario(FloodSimulation.SeverityScenario.NORMAL);
        sim.stepTime(4.0); // 2.5 + (20/120)*0.8*4 = 3.03m

        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));
        Location start = net.getLocation("L01");
        EvacuationManager.ReplanResult res = mgr.planEvacuation(start, null);

        assertTrue(net.getClosedRoads().isEmpty(), "No roads are closed under normal rainfall (" + sim.getCurrentRiverLevelMeters() + "m).");
        assertTrue(sim.getCurrentSeverity() == FloodSeverity.SAFE, "Overall severity is SAFE.");
        assertTrue(res.getRoute() != null && res.getRoute().isSafeNow(), "Safe route calculated: " + (res.getRoute() != null ? res.getRoute().getFormattedPathSummary() : "null"));
    }

    /**
     * TEST 2: Moderate flooding. Some low-lying roads become unsafe. Route avoids those roads.
     */
    private static void test2ModerateFloodingAvoidsUnsafeRoads() throws Exception {
        System.out.println("\n--- TEST 2: Moderate Flooding ---");
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));

        Location start = net.getLocation("L01");
        Shelter s02 = (Shelter) net.getLocation("S02");
        EvacuationRoute initial = mgr.planEvacuation(start, s02).getRoute();

        // Advance river to 4.6m (closes R01, R03, R11, R13 low-lying roads)
        sim.setCurrentRiverLevelDirect(4.6);
        EvacuationManager.ReplanResult replan = mgr.evaluateAndReplanOnFloodChange();
        EvacuationRoute after = replan.getRoute();

        assertTrue(!net.getClosedRoads().isEmpty(), "Low-lying roads closed at 4.6m (closed=" + net.getClosedRoads().size() + ").");
        assertTrue(after != null && after.isSafeNow(), "Safe route to S02 avoids closed roads: " + (after != null ? after.getFormattedPathSummary() : "null"));
        assertTrue(initial != null && !initial.usesSamePath(after), "Route adapted away from closed low-lying roads.");
        for (Road seg : after.getRoadSegments()) {
            assertTrue(seg.getStatus() != RoadStatus.CLOSED, "Segment " + seg.getId() + " is not CLOSED.");
        }
    }

    /**
     * TEST 3: Severe flooding. Bridges become closed. Route changes automatically.
     */
    private static void test3SevereFloodingBridgeClosedReroutes() throws Exception {
        System.out.println("\n--- TEST 3: Severe Flooding & Bridge Closure ---");
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));

        Location start = net.getLocation("L01");
        EvacuationRoute initial = mgr.planEvacuation(start, null).getRoute();
        assertTrue(initial != null && initial.getDestination().getId().equals("S01"),
                "Initial auto route goes across B01 to S01: " + (initial != null ? initial.getFormattedPathSummary() : "null"));

        // River rises to 5.8m: B01 (safety 5.5m) closes!
        List<String> events = sim.setCurrentRiverLevelDirect(5.8);
        EvacuationManager.ReplanResult replan = mgr.evaluateAndReplanOnFloodChange();
        EvacuationRoute rerouted = replan.getRoute();

        assertTrue(net.getRoad("B01").getStatus() == RoadStatus.CLOSED, "Bridge B01 is CLOSED at 5.8m.");
        assertTrue(events.stream().anyMatch(e -> e.contains("Bridge closed")), "Bridge closure warning emitted.");
        assertTrue(rerouted != null && !rerouted.usesSamePath(initial), "Route automatically changed to avoid closed bridge: "
                + (rerouted != null ? rerouted.getFormattedPathSummary() : "null"));
        assertTrue(replan.getAlerts().stream().anyMatch(a -> a.contains("no longer safe") || a.contains("Alternative")),
                "Adaptive route warning emitted.");
    }

    /**
     * TEST 4: Selected shelter becomes flooded. System recommends another safe shelter.
     */
    private static void test4SelectedShelterFloodedSwitchesShelter() throws Exception {
        System.out.println("\n--- TEST 4: Selected Shelter Flooded ---");
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));

        Location start = net.getLocation("L05");
        Shelter s04 = (Shelter) net.getLocation("S04"); // elevation 6.0m
        EvacuationRoute initial = mgr.planEvacuation(start, s04).getRoute();
        assertTrue(initial != null && initial.getDestination().equals(s04), "Initial route targets S04.");

        // River rises to 6.3m -> S04 (elev 6.0m) floods!
        sim.setCurrentRiverLevelDirect(6.3);
        EvacuationManager.ReplanResult replan = mgr.evaluateAndReplanOnFloodChange();
        EvacuationRoute switched = replan.getRoute();

        assertTrue(s04.isFlooded() && !s04.isAvailable(), "Shelter S04 is flooded and unavailable at 6.3m.");
        assertTrue(replan.isShelterChanged(), "System flagged shelter change.");
        assertTrue(switched != null && !switched.getDestination().equals(s04) && ((Shelter) switched.getDestination()).isAvailable(),
                "Switched to alternative safe shelter: " + (switched != null ? switched.getDestination().getName() : "null"));
    }

    /**
     * TEST 5: All possible routes become unsafe. System displays no safe route available.
     */
    private static void test5AllRoutesUnsafeEmergencyWarning() throws Exception {
        System.out.println("\n--- TEST 5: All Routes Unsafe ---");
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));

        Location start = net.getLocation("L01");
        mgr.planEvacuation(start, null);

        // River rises to 7.2m -> R02 (elev 5.7 + 0.6 = 6.3m) and B01/R01/R03 are all CLOSED!
        sim.setCurrentRiverLevelDirect(7.2);
        EvacuationManager.ReplanResult replan = mgr.evaluateAndReplanOnFloodChange();

        assertTrue(replan.getRoute() == null, "No route returned when all outgoing roads from L01 are CLOSED.");
        assertTrue(replan.isEmergencyNoRoute(), "Emergency no-route flag is true.");
        assertTrue(replan.getAlerts().stream().anyMatch(a -> a.contains("No safe route is currently available")),
                "Emergency warning message generated.");
    }

    /**
     * TEST 6: Simulation is reset. Map and route return to initial state.
     */
    private static void test6ResetRestoresInitialState() throws Exception {
        System.out.println("\n--- TEST 6: Reset Simulation ---");
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));

        Location start = net.getLocation("L01");
        EvacuationRoute initial = mgr.planEvacuation(start, null).getRoute();

        sim.setCurrentRiverLevelDirect(7.2);
        mgr.evaluateAndReplanOnFloodChange();
        assertTrue(mgr.getActiveRoute() == null, "Route was null during extreme flood.");

        sim.reset();
        EvacuationManager.ReplanResult restored = mgr.evaluateAndReplanOnFloodChange();
        assertTrue(Math.abs(sim.getCurrentRiverLevelMeters() - 2.5) < 0.001, "River level reset to 2.5m.");
        assertTrue(net.getClosedRoads().isEmpty(), "All roads restored to open.");
        assertTrue(restored.getRoute() != null && restored.getRoute().usesSamePath(initial),
                "Initial evacuation route restored after reset.");
    }

    private static void testValidationAndEdgeCases() throws Exception {
        System.out.println("\n--- VALIDATION & EDGE CASE TESTS ---");
        RoadNetwork net = loadSampleNetwork();
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));

        boolean caughtNullStart = false;
        try {
            mgr.planEvacuation(null, null);
        } catch (IllegalArgumentException ex) {
            caughtNullStart = true;
        }
        assertTrue(caughtNullStart, "Null starting location properly rejected.");

        boolean caughtInvalidRain = false;
        try {
            FloodModel.validateRainfall(400.0);
        } catch (IllegalArgumentException ex) {
            caughtInvalidRain = true;
        }
        assertTrue(caughtInvalidRain, "Rainfall > 250 mm/hr properly rejected.");

        boolean caughtNegativeLevel = false;
        try {
            FloodModel.validateRiverLevel(-1.0);
        } catch (IllegalArgumentException ex) {
            caughtNegativeLevel = true;
        }
        assertTrue(caughtNegativeLevel, "Negative river level properly rejected.");

        // Full shelter capacity test
        Shelter s01 = (Shelter) net.getLocation("S01");
        s01.setCurrentOccupancy(s01.getCapacity());
        assertTrue(s01.isFull() && !s01.isAvailable(), "Full shelter marked unavailable.");
        EvacuationManager.ReplanResult fullRes = mgr.planEvacuation(net.getLocation("L01"), s01);
        assertTrue(fullRes.isShelterChanged() && fullRes.getRoute() != null
                && !fullRes.getRoute().getDestination().equals(s01),
                "Full target shelter triggers safe alternative shelter recommendation.");
    }

    private static void testAStarMatchesDijkstraOptimality() throws Exception {
        System.out.println("\n--- DIJKSTRA vs A* CONSISTENCY TEST ---");
        RoadNetwork net = loadSampleNetwork();
        Location start = net.getLocation("L01");
        Shelter dest = (Shelter) net.getLocation("S02");

        EvacuationRoute dRoute = new DijkstraRoutePlanner().findRoute(net, start, dest);
        EvacuationRoute aRoute = new AStarRoutePlanner().findRoute(net, start, dest);

        assertTrue(dRoute != null && aRoute != null, "Both Dijkstra and A* found routes from L01 to S02.");
        assertTrue(Math.abs(dRoute.getTotalRoutingCost() - aRoute.getTotalRoutingCost()) < 0.01,
                "A* routing cost matches Dijkstra optimal cost (" + String.format("%.2f", dRoute.getTotalRoutingCost()) + ").");
    }

    private static void testReportGenerationAndCsvErrors() throws Exception {
        System.out.println("\n--- REPORT GENERATION & CSV ERROR HANDLING ---");
        DataManager dm = new DataManager();
        RoadNetwork net = loadSampleNetwork();
        FloodSimulation sim = new FloodSimulation(net, new FloodModel());
        EvacuationManager mgr = new EvacuationManager(net, new RoutePlanner(new DijkstraRoutePlanner()));
        EvacuationRoute route = mgr.planEvacuation(net.getLocation("L01"), null).getRoute();

        SimulationReport report = new SimulationReport(sim, net, route, (Shelter) route.getDestination(), "Dijkstra's Algorithm");
        String txt = report.toTextReport();
        String csv = report.toCsvReport();
        assertTrue(txt.contains("Chikkodi-Sadalga") && txt.contains("EVACUATION ROUTE RECOMMENDATION"),
                "Text report contains required sections.");
        assertTrue(csv.contains("Scenario,SeverityScenario") && csv.contains("Evacuation,Path"),
                "CSV report contains structured rows.");

        boolean caughtMissingFile = false;
        try {
            dm.loadNetwork("data/does_not_exist.csv", DataManager.DEFAULT_ROADS_CSV);
        } catch (DataManager.CsvLoadException ex) {
            caughtMissingFile = true;
        }
        assertTrue(caughtMissingFile, "Missing CSV throws descriptive CsvLoadException.");

        File badCsv = Files.createTempFile("bad_locations", ".csv").toFile();
        badCsv.deleteOnExit();
        dm.saveTextFile(badCsv, "BAD,ROW,ONLY_THREE_COLS\n");
        boolean caughtMalformed = false;
        try {
            dm.loadNetwork(badCsv.getAbsolutePath(), DataManager.DEFAULT_ROADS_CSV);
        } catch (DataManager.CsvLoadException ex) {
            caughtMalformed = true;
        }
        assertTrue(caughtMalformed, "Malformed CSV throws descriptive CsvLoadException.");
    }
}
