package com.floodsim.gui;

import com.floodsim.model.Location;
import com.floodsim.model.Road;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;
import com.floodsim.routing.AStarRoutePlanner;
import com.floodsim.routing.DijkstraRoutePlanner;
import com.floodsim.routing.EvacuationRoute;
import com.floodsim.routing.RouteStrategy;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

/**
 * Interactive evacuation route planning panel allowing selection of starting point,
 * target shelter (or nearest safe shelter), routing algorithm (Dijkstra / A*),
 * and displaying route summary & segment details.
 */
public class EvacuationControlPanel extends JPanel {

    public interface EvacuationListener {
        void onCalculateRoute(Location start, Shelter shelterOrNullForAuto, RouteStrategy strategy);
        void onClearRoute();
    }

    private static class ShelterOption {
        final Shelter shelter; // null = Auto Nearest

        ShelterOption(Shelter shelter) {
            this.shelter = shelter;
        }

        @Override
        public String toString() {
            if (shelter == null) {
                return "Auto: Nearest Safe Shelter";
            }
            return shelter.getId() + " - " + shelter.getName().replace("(Simulated)", "").trim()
                    + " [" + shelter.getSafetyStatusLabel() + "]";
        }
    }

    private final JComboBox<Location> startCombo;
    private final JComboBox<ShelterOption> shelterCombo;
    private final JComboBox<String> algorithmCombo;
    private final JTextArea routeDetailsArea;
    private final RoadNetwork network;

    public EvacuationControlPanel(RoadNetwork network, EvacuationListener listener) {
        this.network = network;
        setLayout(new BorderLayout(6, 6));
        setBackground(Theme.CARD_BG);
        setBorder(Theme.createCardBorder());

        JLabel title = new JLabel("Adaptive Evacuation Route Planner");
        title.setFont(Theme.FONT_SECTION);
        title.setForeground(Theme.TEXT_PRIMARY);
        add(title, BorderLayout.NORTH);

        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setOpaque(false);

        startCombo = new JComboBox<>();
        startCombo.setMaximumSize(new Dimension(240, 26));
        for (Location loc : network.getAllLocations()) {
            if (!(loc instanceof Shelter)) {
                startCombo.addItem(loc);
            }
        }

        shelterCombo = new JComboBox<>();
        shelterCombo.setMaximumSize(new Dimension(240, 26));
        refreshShelterOptions(null);

        algorithmCombo = new JComboBox<>(new String[]{"Dijkstra's Algorithm", "A* Search Algorithm"});
        algorithmCombo.setMaximumSize(new Dimension(240, 26));

        JPanel grid = new JPanel(new GridLayout(3, 2, 6, 6));
        grid.setOpaque(false);
        grid.add(new JLabel("Start Location:"));
        grid.add(startCombo);
        grid.add(new JLabel("Target Shelter:"));
        grid.add(shelterCombo);
        grid.add(new JLabel("Algorithm:"));
        grid.add(algorithmCombo);

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 6, 6));
        btnRow.setOpaque(false);
        JButton calcBtn = Theme.createActionButton("Calculate Route", Theme.ACCENT_BLUE);
        JButton clearBtn = Theme.createActionButton("Clear Route", new Color(100, 116, 139));
        btnRow.add(calcBtn);
        btnRow.add(clearBtn);

        routeDetailsArea = new JTextArea(6, 24);
        routeDetailsArea.setEditable(false);
        routeDetailsArea.setFont(Theme.FONT_MONO);
        routeDetailsArea.setBackground(new Color(248, 250, 252));
        routeDetailsArea.setText("Select a starting location and click 'Calculate Route'.");

        controls.add(grid);
        controls.add(Box.createVerticalStrut(6));
        controls.add(btnRow);
        controls.add(Box.createVerticalStrut(6));

        add(controls, BorderLayout.CENTER);
        add(new JScrollPane(routeDetailsArea), BorderLayout.SOUTH);

        calcBtn.addActionListener(e -> {
            Location start = (Location) startCombo.getSelectedItem();
            ShelterOption opt = (ShelterOption) shelterCombo.getSelectedItem();
            Shelter target = (opt == null) ? null : opt.shelter;
            listener.onCalculateRoute(start, target, getSelectedStrategy());
        });

        clearBtn.addActionListener(e -> listener.onClearRoute());

        setPreferredSize(new Dimension(320, 336));
        setMinimumSize(new Dimension(280, 320));
    }

    public RouteStrategy getSelectedStrategy() {
        String selected = (String) algorithmCombo.getSelectedItem();
        if (selected != null && selected.startsWith("A*")) {
            return new AStarRoutePlanner();
        }
        return new DijkstraRoutePlanner();
    }

    public Location getSelectedStartLocation() {
        return (Location) startCombo.getSelectedItem();
    }

    public void setSelectedStartLocation(Location location) {
        if (location != null && !(location instanceof Shelter)) {
            startCombo.setSelectedItem(location);
        }
    }

    public void setSelectedShelter(Shelter shelter) {
        for (int i = 0; i < shelterCombo.getItemCount(); i++) {
            ShelterOption opt = shelterCombo.getItemAt(i);
            if ((shelter == null && opt.shelter == null)
                    || (shelter != null && shelter.equals(opt.shelter))) {
                shelterCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    public Shelter getSelectedShelter() {
        ShelterOption opt = (ShelterOption) shelterCombo.getSelectedItem();
        return opt == null ? null : opt.shelter;
    }

    public void refreshShelterOptions(Shelter preserveSelection) {
        DefaultComboBoxModel<ShelterOption> model = new DefaultComboBoxModel<>();
        model.addElement(new ShelterOption(null));
        List<Shelter> shelters = network.getAllShelters();
        for (Shelter s : shelters) {
            model.addElement(new ShelterOption(s));
        }
        shelterCombo.setModel(model);
        setSelectedShelter(preserveSelection);
    }

    public void updateRouteSummary(EvacuationRoute route, boolean emergencyNoRoute) {
        if (route == null) {
            if (emergencyNoRoute) {
                routeDetailsArea.setText("EMERGENCY WARNING:\nNo safe evacuation route is currently available.\nAll outgoing roads/bridges or shelters are unsafe.");
            } else {
                routeDetailsArea.setText("No active route. Select a start location and click 'Calculate Route'.");
            }
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Algorithm : ").append(route.getAlgorithmName()).append("\n");
        sb.append("Shelter   : ").append(route.getDestination().getName()).append("\n");
        sb.append("Path      : ").append(route.getFormattedPathSummary()).append("\n");
        sb.append(String.format("Distance  : %.2f km | Time: %.1f min | Segments: %d%n",
                route.getTotalDistanceKm(), route.getEstimatedTimeMinutes(), route.getSegmentCount()));
        if (route.hasFloodedCautionSegment()) {
            sb.append("Note      : Route contains partially flooded caution road(s).\n");
        }
        sb.append("Segments  :\n");
        for (Road seg : route.getRoadSegments()) {
            sb.append(String.format(" - %s [%s, %.2f km, %.1f min]%n",
                    seg.getName(), seg.getStatus(), seg.getDistanceKm(), seg.getEstimatedTravelTimeMinutes()));
        }
        routeDetailsArea.setText(sb.toString());
        routeDetailsArea.setCaretPosition(0);
    }
}
