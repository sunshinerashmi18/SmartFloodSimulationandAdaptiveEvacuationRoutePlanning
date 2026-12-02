package com.floodsim.gui;

import com.floodsim.data.DataManager;
import com.floodsim.data.SimulationReport;
import com.floodsim.model.Bridge;
import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;
import com.floodsim.routing.AStarRoutePlanner;
import com.floodsim.routing.DijkstraRoutePlanner;
import com.floodsim.routing.EvacuationManager;
import com.floodsim.routing.EvacuationRoute;
import com.floodsim.routing.RoutePlanner;
import com.floodsim.routing.RouteStrategy;
import com.floodsim.simulation.FloodModel;
import com.floodsim.simulation.FloodSimulation;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main application frame integrating the dark navy sidebar navigation,
 * disaster management dashboard, interactive flood map, adaptive evacuation planner,
 * shelter manager, and report generator.
 */
public class MainFrame extends JFrame {

    private static final String VIEW_DASHBOARD = "DASHBOARD";
    private static final String VIEW_SIMULATION = "SIMULATION";
    private static final String VIEW_EVACUATION = "EVACUATION";
    private static final String VIEW_SHELTERS = "SHELTERS";
    private static final String VIEW_REPORTS = "REPORTS";
    private static final String VIEW_ABOUT = "ABOUT";

    private final DataManager dataManager;
    private final RoadNetwork network;
    private final FloodSimulation simulation;
    private final EvacuationManager evacuationManager;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final Map<String, JButton> sidebarButtons = new LinkedHashMap<>();

    private final DashboardPanel dashboardPanel;
    private final MapPanel mapPanel;
    private final SimulationControlPanel simControlPanel;
    private final EvacuationControlPanel evacControlPanel;
    private final SheltersPanel sheltersPanel;
    private final ReportsPanel reportsPanel;

    private final DefaultTableModel simLocationsTableModel;
    private final DefaultTableModel simRoadsTableModel;
    private final DefaultTableModel evacSegmentsTableModel;
    private final JLabel algorithmComparisonLabel = new JLabel(" ");

    private final Timer simulationTimer;
    private boolean lastNoRouteEmergency = false;

    public MainFrame(DataManager dataManager, RoadNetwork network) {
        this.dataManager = dataManager;
        this.network = network;
        this.simulation = new FloodSimulation(network, new FloodModel());
        this.evacuationManager = new EvacuationManager(network, new RoutePlanner(new DijkstraRoutePlanner()));

        setTitle("Smart Flood Simulation & Adaptive Evacuation Route Planning - Chikkodi-Sadalga (Educational Prototype)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 680));
        setPreferredSize(new Dimension(1280, 735));
        setLayout(new BorderLayout());

        // Core Panels
        this.dashboardPanel = new DashboardPanel();
        this.mapPanel = new MapPanel(network);
        this.simControlPanel = new SimulationControlPanel(simulation, createSimulationListener());
        this.evacControlPanel = new EvacuationControlPanel(network, createEvacuationListener());
        this.sheltersPanel = new SheltersPanel(network, createShelterListener());
        this.reportsPanel = new ReportsPanel(dataManager, this::buildCurrentReport);

        this.simLocationsTableModel = new DefaultTableModel(
                new String[]{"ID", "Location Name", "Type", "Elev (m)", "Water Depth (m)", "Severity"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        this.simRoadsTableModel = new DefaultTableModel(
                new String[]{"ID", "Road / Bridge Name", "Kind", "Elev (m)", "Threshold (m)", "Water (m)", "Risk %", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        this.evacSegmentsTableModel = new DefaultTableModel(
                new String[]{"Step", "Road / Bridge ID", "Name", "Type", "Distance (km)", "Effective Speed", "Time (min)", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        // Map click interaction
        mapPanel.setOnLocationClicked(loc -> {
            if (loc instanceof Shelter shelter) {
                evacControlPanel.setSelectedShelter(shelter);
                dashboardPanel.appendAlert("Selected target shelter from map: " + shelter.getName());
                calculateEvacuationRoute(evacControlPanel.getSelectedStartLocation(), shelter,
                        evacControlPanel.getSelectedStrategy());
            } else {
                evacControlPanel.setSelectedStartLocation(loc);
                dashboardPanel.appendAlert("Selected starting location from map: " + loc.getName());
                calculateEvacuationRoute(loc, evacControlPanel.getSelectedShelter(),
                        evacControlPanel.getSelectedStrategy());
            }
        });

        // Assemble Frame
        add(buildSidebar(), BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout(0, 0));
        mainArea.setBackground(Theme.BG_MAIN);
        mainArea.add(buildTopHeader(), BorderLayout.NORTH);

        contentCards.setBackground(Theme.BG_MAIN);
        contentCards.add(buildDashboardView(), VIEW_DASHBOARD);
        contentCards.add(buildSimulationDetailView(), VIEW_SIMULATION);
        contentCards.add(buildEvacuationDetailView(), VIEW_EVACUATION);
        contentCards.add(sheltersPanel, VIEW_SHELTERS);
        contentCards.add(reportsPanel, VIEW_REPORTS);
        contentCards.add(new AboutPanel(), VIEW_ABOUT);
        mainArea.add(contentCards, BorderLayout.CENTER);
        mainArea.add(buildDisclaimerFooter(), BorderLayout.SOUTH);

        add(mainArea, BorderLayout.CENTER);

        // Swing Timer for deterministic time progression (every 800 ms advances 0.5 simulation hour)
        simulationTimer = new Timer(800, e -> onSimulationTick());

        // Initialize default route from L01 (Sadalga Riverside Sector) to Auto Nearest Shelter
        Location defaultStart = network.getLocation("L01");
        if (defaultStart != null) {
            evacControlPanel.setSelectedStartLocation(defaultStart);
            evacuationManager.planEvacuation(defaultStart, null);
        }

        switchView(VIEW_DASHBOARD);
        refreshAllUI();
        dashboardPanel.appendAlert("Loaded Chikkodi-Sadalga schematic dataset: "
                + network.getAllLocations().size() + " locations, " + network.getAllRoads().size() + " road segments.");
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(185, 680));
        sidebar.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));

        JLabel brandTitle = new JLabel("FLOOD GUARD");
        brandTitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 18));
        brandTitle.setForeground(Theme.ACCENT_CYAN);
        brandTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel brandSub = new JLabel("Chikkodi-Sadalga Sim");
        brandSub.setFont(Theme.FONT_SMALL);
        brandSub.setForeground(new Color(148, 163, 184));
        brandSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(brandTitle);
        sidebar.add(brandSub);
        sidebar.add(Box.createVerticalStrut(22));

        addSidebarButton(sidebar, "Dashboard", VIEW_DASHBOARD);
        addSidebarButton(sidebar, "Flood Simulation", VIEW_SIMULATION);
        addSidebarButton(sidebar, "Evacuation Planning", VIEW_EVACUATION);
        addSidebarButton(sidebar, "Shelters", VIEW_SHELTERS);
        addSidebarButton(sidebar, "Reports", VIEW_REPORTS);
        addSidebarButton(sidebar, "About Project", VIEW_ABOUT);

        sidebar.add(Box.createVerticalGlue());

        JLabel modeBadge = new JLabel("<html><b>OFFLINE PROTOTYPE</b><br/>Java Swing + AWT<br/>Dijkstra & A* Ready</html>");
        modeBadge.setFont(Theme.FONT_SMALL);
        modeBadge.setForeground(new Color(148, 163, 184));
        modeBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 65, 85), 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        modeBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(modeBadge);

        return sidebar;
    }

    private void addSidebarButton(JPanel sidebar, String text, String viewKey) {
        JButton btn = new JButton(text);
        btn.setFont(Theme.FONT_BODY_BOLD);
        btn.setForeground(Theme.TEXT_LIGHT);
        btn.setBackground(Theme.SIDEBAR_BG);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(190, 40));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchView(viewKey));

        sidebarButtons.put(viewKey, btn);
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(6));
    }

    private void switchView(String viewKey) {
        cardLayout.show(contentCards, viewKey);
        for (Map.Entry<String, JButton> entry : sidebarButtons.entrySet()) {
            boolean active = entry.getKey().equals(viewKey);
            entry.getValue().setBackground(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR_BG);
        }
        if (VIEW_REPORTS.equals(viewKey)) {
            reportsPanel.refreshReport();
        }
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER_COLOR),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));

        JLabel title = new JLabel("Smart Flood Simulation & Adaptive Evacuation Route Planning");
        title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 15));
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel region = new JLabel("Chikkodi-Sadalga, Belagavi (Illustrative Prototype)");
        region.setFont(Theme.FONT_SMALL);
        region.setForeground(Theme.TEXT_MUTED);

        header.add(title, BorderLayout.WEST);
        header.add(region, BorderLayout.EAST);
        return header;
    }

    private JPanel buildDashboardView() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(Theme.BG_MAIN);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        root.add(dashboardPanel, BorderLayout.NORTH);

        JPanel mapWrapper = Theme.createCardPanel();
        mapWrapper.setLayout(new BorderLayout());
        mapWrapper.add(mapPanel, BorderLayout.CENTER);

        // Right command column: tabbed Simulation/Evacuation controls + Alert Log
        JTabbedPane controlTabs = new JTabbedPane();
        controlTabs.setFont(Theme.FONT_BODY_BOLD);
        controlTabs.addTab("Simulation", simControlPanel);
        controlTabs.addTab("Evacuation", evacControlPanel);

        JPanel rightColumn = new JPanel(new BorderLayout(8, 8));
        rightColumn.setOpaque(false);
        rightColumn.setPreferredSize(new Dimension(335, 500));
        rightColumn.setMinimumSize(new Dimension(300, 420));
        rightColumn.add(controlTabs, BorderLayout.NORTH);
        rightColumn.add(dashboardPanel.createAlertLogWidget(), BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, mapWrapper, rightColumn);
        splitPane.setResizeWeight(0.74);
        splitPane.setDividerSize(5);
        splitPane.setBorder(null);
        splitPane.setOpaque(false);
        SwingUtilities.invokeLater(() -> splitPane.setDividerLocation(0.69));

        root.add(splitPane, BorderLayout.CENTER);
        return root;
    }

    private JPanel buildSimulationDetailView() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(Theme.BG_MAIN);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topBar = Theme.createCardPanel();
        topBar.setLayout(new BorderLayout());
        JLabel title = new JLabel("Live Flood Telemetry: Locations, Roads & Bridges");
        title.setFont(Theme.FONT_TITLE);
        JPanel quickBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickBtns.setOpaque(false);
        JButton advBtn = Theme.createActionButton("Advance Flood (+0.5m)", Theme.ACCENT_BLUE);
        JButton rstBtn = Theme.createActionButton("Reset Simulation", new Color(71, 85, 105));
        advBtn.addActionListener(e -> advanceFloodStep());
        rstBtn.addActionListener(e -> resetSimulation());
        quickBtns.add(advBtn);
        quickBtns.add(rstBtn);
        topBar.add(title, BorderLayout.WEST);
        topBar.add(quickBtns, BorderLayout.EAST);

        JTable locTable = new JTable(simLocationsTableModel);
        locTable.setRowHeight(24);
        locTable.setFont(Theme.FONT_BODY);
        locTable.getTableHeader().setFont(Theme.FONT_BODY_BOLD);

        JTable roadTable = new JTable(simRoadsTableModel);
        roadTable.setRowHeight(24);
        roadTable.setFont(Theme.FONT_BODY);
        roadTable.getTableHeader().setFont(Theme.FONT_BODY_BOLD);

        JPanel locCard = Theme.createCardPanel();
        locCard.setLayout(new BorderLayout(6, 6));
        JLabel lLbl = new JLabel("Locations Flood Classification");
        lLbl.setFont(Theme.FONT_SECTION);
        locCard.add(lLbl, BorderLayout.NORTH);
        locCard.add(new JScrollPane(locTable), BorderLayout.CENTER);

        JPanel roadCard = Theme.createCardPanel();
        roadCard.setLayout(new BorderLayout(6, 6));
        JLabel rLbl = new JLabel("Roads & Bridges Safety Status");
        rLbl.setFont(Theme.FONT_SECTION);
        roadCard.add(rLbl, BorderLayout.NORTH);
        roadCard.add(new JScrollPane(roadTable), BorderLayout.CENTER);

        JPanel tablesGrid = new JPanel(new GridLayout(2, 1, 10, 10));
        tablesGrid.setOpaque(false);
        tablesGrid.add(locCard);
        tablesGrid.add(roadCard);

        panel.add(topBar, BorderLayout.NORTH);
        panel.add(tablesGrid, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildEvacuationDetailView() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(Theme.BG_MAIN);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel topCard = Theme.createCardPanel();
        topCard.setLayout(new BorderLayout(8, 8));
        JLabel title = new JLabel("Evacuation Route Segment Breakdown & Algorithm Comparison");
        title.setFont(Theme.FONT_TITLE);

        JButton compareBtn = Theme.createActionButton("Compare Dijkstra vs A*", Theme.ACCENT_DARK_BLUE);
        compareBtn.addActionListener(e -> compareAlgorithms());
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(compareBtn, BorderLayout.EAST);

        algorithmComparisonLabel.setFont(Theme.FONT_BODY);
        algorithmComparisonLabel.setForeground(Theme.TEXT_MUTED);

        topCard.add(header, BorderLayout.NORTH);
        topCard.add(algorithmComparisonLabel, BorderLayout.SOUTH);

        JTable segTable = new JTable(evacSegmentsTableModel);
        segTable.setRowHeight(26);
        segTable.setFont(Theme.FONT_BODY);
        segTable.getTableHeader().setFont(Theme.FONT_BODY_BOLD);

        JPanel tableCard = Theme.createCardPanel();
        tableCard.setLayout(new BorderLayout(6, 6));
        tableCard.add(new JLabel("Recommended Route Turn-by-Turn Segments"), BorderLayout.NORTH);
        tableCard.add(new JScrollPane(segTable), BorderLayout.CENTER);

        panel.add(topCard, BorderLayout.NORTH);
        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDisclaimerFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 5));
        footer.setBackground(new Color(226, 232, 240));
        JLabel note = new JLabel(
                "Educational Prototype Notice: Simulated schematic data inspired by Chikkodi-Sadalga (Belagavi, Karnataka). "
                + "Not an official emergency navigation system.");
        note.setFont(Theme.FONT_SMALL);
        note.setForeground(Theme.TEXT_MUTED);
        footer.add(note);
        return footer;
    }

    private SimulationControlPanel.SimulationListener createSimulationListener() {
        return new SimulationControlPanel.SimulationListener() {
            @Override
            public void onParametersChanged() {
                if (!simulation.isRunning() && simulation.getElapsedHours() == 0.0) {
                    applyFloodChangeAndReplan(List.of());
                }
            }

            @Override
            public void onStartClicked() {
                if (simulation.isCompleted()) {
                    simulation.reset();
                }
                simulation.setRunning(true);
                simulationTimer.start();
                dashboardPanel.appendAlert("Simulation started (Rainfall: "
                        + (int) simulation.getRainfallMmPerHr() + " mm/hr, Scenario: "
                        + simulation.getSeverityScenario().getLabel() + ").");
                refreshAllUI();
            }

            @Override
            public void onPauseClicked() {
                simulation.setRunning(false);
                simulationTimer.stop();
                dashboardPanel.appendAlert("Simulation paused at "
                        + String.format("%.1f hrs (River: %.2fm).",
                        simulation.getElapsedHours(), simulation.getCurrentRiverLevelMeters()));
                refreshAllUI();
            }

            @Override
            public void onResetClicked() {
                resetSimulation();
            }

            @Override
            public void onAdvanceFloodClicked() {
                advanceFloodStep();
            }

            @Override
            public void onDirectRiverLevelChanged(double newLevel) {
                try {
                    List<String> events = simulation.setCurrentRiverLevelDirect(newLevel);
                    applyFloodChangeAndReplan(events);
                } catch (IllegalArgumentException ex) {
                    JOptionPane.showMessageDialog(MainFrame.this, ex.getMessage(),
                            "Invalid Flood Level", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
    }

    private EvacuationControlPanel.EvacuationListener createEvacuationListener() {
        return new EvacuationControlPanel.EvacuationListener() {
            @Override
            public void onCalculateRoute(Location start, Shelter shelterOrNullForAuto, RouteStrategy strategy) {
                calculateEvacuationRoute(start, shelterOrNullForAuto, strategy);
            }

            @Override
            public void onClearRoute() {
                evacuationManager.clearRoute();
                lastNoRouteEmergency = false;
                dashboardPanel.appendAlert("Evacuation route cleared.");
                refreshAllUI();
            }
        };
    }

    private SheltersPanel.ShelterActionListener createShelterListener() {
        return new SheltersPanel.ShelterActionListener() {
            @Override
            public void onShelterStateUpdated(String alertMessage) {
                dashboardPanel.appendAlert(alertMessage);
                EvacuationManager.ReplanResult result = evacuationManager.evaluateAndReplanOnFloodChange();
                lastNoRouteEmergency = result.isEmergencyNoRoute();
                for (String a : result.getAlerts()) {
                    dashboardPanel.appendAlert(a);
                }
                refreshAllUI();
            }

            @Override
            public void onTargetShelterSelected(Shelter shelter) {
                evacControlPanel.setSelectedShelter(shelter);
                calculateEvacuationRoute(evacControlPanel.getSelectedStartLocation(), shelter,
                        evacControlPanel.getSelectedStrategy());
                switchView(VIEW_DASHBOARD);
            }
        };
    }

    private void onSimulationTick() {
        if (!simulation.isRunning()) {
            simulationTimer.stop();
            return;
        }
        List<String> events = simulation.stepTime(0.5);
        applyFloodChangeAndReplan(events);
        if (simulation.isCompleted()) {
            simulation.setRunning(false);
            simulationTimer.stop();
            dashboardPanel.appendAlert("Simulation completed configured duration (" + simulation.getDurationHours() + " hrs).");
            refreshAllUI();
        }
    }

    private void advanceFloodStep() {
        if (simulation.getCurrentRiverLevelMeters() >= FloodModel.MAX_RIVER_LEVEL_M) {
            JOptionPane.showMessageDialog(this,
                    "Flood level has reached the maximum simulated limit (12.0 m).",
                    "Maximum Flood Level", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<String> events = simulation.advanceFloodLevel(0.5);
        applyFloodChangeAndReplan(events);
    }

    private void resetSimulation() {
        simulationTimer.stop();
        simulation.reset();
        lastNoRouteEmergency = false;
        dashboardPanel.appendAlert("Simulation reset to initial conditions (River: "
                + String.format("%.2fm", simulation.getCurrentRiverLevelMeters()) + ").");
        EvacuationManager.ReplanResult result = evacuationManager.evaluateAndReplanOnFloodChange();
        lastNoRouteEmergency = result.isEmergencyNoRoute();
        for (String a : result.getAlerts()) {
            dashboardPanel.appendAlert(a);
        }
        refreshAllUI();
    }

    private void applyFloodChangeAndReplan(List<String> simEvents) {
        for (String ev : simEvents) {
            dashboardPanel.appendAlert(ev);
        }
        EvacuationManager.ReplanResult replan = evacuationManager.evaluateAndReplanOnFloodChange();
        lastNoRouteEmergency = replan.isEmergencyNoRoute();
        for (String alert : replan.getAlerts()) {
            dashboardPanel.appendAlert(alert);
        }
        refreshAllUI();
    }

    private void calculateEvacuationRoute(Location start, Shelter targetShelter, RouteStrategy strategy) {
        if (start == null) {
            JOptionPane.showMessageDialog(this, "Please select a starting location.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        evacuationManager.getRoutePlanner().setStrategy(strategy);
        EvacuationManager.ReplanResult result = evacuationManager.planEvacuation(start, targetShelter);
        lastNoRouteEmergency = result.isEmergencyNoRoute();
        for (String alert : result.getAlerts()) {
            dashboardPanel.appendAlert(alert);
        }
        if (result.isEmergencyNoRoute()) {
            JOptionPane.showMessageDialog(this,
                    "No safe evacuation route is currently available from " + start.getName() + "!",
                    "Emergency Evacuation Warning", JOptionPane.ERROR_MESSAGE);
        }
        refreshAllUI();
    }

    private void compareAlgorithms() {
        Location start = evacuationManager.getStartLocation();
        if (start == null) {
            JOptionPane.showMessageDialog(this, "Select a starting location first.",
                    "No Start Location", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Shelter target = evacuationManager.getPreferredShelter();

        RoutePlanner dijkstra = new RoutePlanner(new DijkstraRoutePlanner());
        RoutePlanner astar = new RoutePlanner(new AStarRoutePlanner());

        EvacuationRoute dRoute = (target != null)
                ? dijkstra.findSafeRoute(network, start, target)
                : dijkstra.findNearestSafeShelterRoute(network, start);
        EvacuationRoute aRoute = (target != null)
                ? astar.findSafeRoute(network, start, target)
                : astar.findNearestSafeShelterRoute(network, start);

        if (dRoute == null || aRoute == null) {
            algorithmComparisonLabel.setText("Comparison: No safe route available under current flood conditions.");
        } else {
            algorithmComparisonLabel.setText(String.format(
                    "Dijkstra: %s (%.2f km, %.1f min)   |   A*: %s (%.2f km, %.1f min)",
                    dRoute.getFormattedPathSummary(), dRoute.getTotalDistanceKm(), dRoute.getEstimatedTimeMinutes(),
                    aRoute.getFormattedPathSummary(), aRoute.getTotalDistanceKm(), aRoute.getEstimatedTimeMinutes()));
        }
    }

    private void refreshAllUI() {
        EvacuationRoute active = evacuationManager.getActiveRoute();
        Shelter displayShelter = (active != null && active.getDestination() instanceof Shelter s)
                ? s
                : evacuationManager.getPreferredShelter();

        simControlPanel.syncFromSimulation(simulation);
        evacControlPanel.refreshShelterOptions(evacuationManager.getPreferredShelter());
        evacControlPanel.updateRouteSummary(active, lastNoRouteEmergency);
        dashboardPanel.updateMetrics(simulation, network, active, lastNoRouteEmergency);
        mapPanel.updateMapState(
                simulation.getCurrentRiverLevelMeters(),
                evacuationManager.getStartLocation(),
                displayShelter,
                active);
        sheltersPanel.refresh();
        refreshTelemetryTables(active);
        reportsPanel.refreshReport();
    }

    private void refreshTelemetryTables(EvacuationRoute active) {
        simLocationsTableModel.setRowCount(0);
        for (Location loc : network.getAllLocations()) {
            simLocationsTableModel.addRow(new Object[]{
                    loc.getId(),
                    loc.getName(),
                    loc.getLocationType().getDisplayName(),
                    String.format("%.1f", loc.getElevationMeters()),
                    String.format("%.2f", loc.getCurrentWaterDepth()),
                    loc.getFloodSeverity().getLabel()
            });
        }

        simRoadsTableModel.setRowCount(0);
        for (Road road : network.getAllRoads()) {
            String kind = (road instanceof Bridge) ? "Bridge" : "Road";
            String thresh = (road instanceof Bridge b)
                    ? String.format("%.2f (River)", b.getBridgeSafetyWaterLevel())
                    : String.format("%.2f (Depth)", road.getFloodThresholdMeters());
            simRoadsTableModel.addRow(new Object[]{
                    road.getId(),
                    road.getName(),
                    kind,
                    String.format("%.1f", road.getRoadElevationMeters()),
                    thresh,
                    String.format("%.2f", road.getCurrentWaterDepth()),
                    String.format("%.0f%%", road.getRiskValue()),
                    road.getStatus().getLabel()
            });
        }

        evacSegmentsTableModel.setRowCount(0);
        if (active != null) {
            List<Road> segs = active.getRoadSegments();
            for (int i = 0; i < segs.size(); i++) {
                Road seg = segs.get(i);
                evacSegmentsTableModel.addRow(new Object[]{
                        i + 1,
                        seg.getId(),
                        seg.getName(),
                        seg.isBridge() ? "Bridge" : "Road",
                        String.format("%.2f", seg.getDistanceKm()),
                        String.format("%.1f km/h", seg.getEffectiveSpeedKmh()),
                        String.format("%.1f", seg.getEstimatedTravelTimeMinutes()),
                        seg.getStatus().getLabel()
                });
            }
        }
    }

    private SimulationReport buildCurrentReport() {
        EvacuationRoute active = evacuationManager.getActiveRoute();
        Shelter target = (active != null && active.getDestination() instanceof Shelter s)
                ? s
                : evacuationManager.getPreferredShelter();
        return new SimulationReport(
                simulation,
                network,
                active,
                target,
                evacuationManager.getRoutePlanner().getStrategy().getAlgorithmName());
    }
}
