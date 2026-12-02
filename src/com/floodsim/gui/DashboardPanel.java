package com.floodsim.gui;

import com.floodsim.model.FloodSeverity;
import com.floodsim.network.RoadNetwork;
import com.floodsim.routing.EvacuationRoute;
import com.floodsim.simulation.FloodSimulation;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Displays top-level KPI statistics cards (2x4 spacious grid) and the Emergency Alert / Warning log.
 */
public class DashboardPanel extends JPanel {

    private final JLabel riverLevelValue = new JLabel("2.50 m");
    private final JLabel rainfallValue = new JLabel("35 mm/hr");
    private final JLabel severityValue = new JLabel("Safe");
    private final JLabel roadsStatusValue = new JLabel("0 Flooded / 0 Closed");
    private final JLabel affectedLocationsValue = new JLabel("0 Areas");
    private final JLabel sheltersValue = new JLabel("4 / 4 Open");
    private final JLabel routeDistanceValue = new JLabel("--");
    private final JLabel routeTimeValue = new JLabel("--");

    private final JPanel severityCard;
    private final JLabel alertBannerLabel = new JLabel("SYSTEM READY: Monitoring simulated Chikkodi-Sadalga network.");
    private final JPanel alertBannerPanel = new JPanel(new BorderLayout());
    private final JTextArea alertLogArea = new JTextArea(6, 26);

    public DashboardPanel() {
        setLayout(new BorderLayout(8, 8));
        setOpaque(false);

        // 2 rows x 4 columns prevents horizontal text truncation on standard laptop screens
        JPanel kpiGrid = new JPanel(new GridLayout(2, 4, 8, 6));
        kpiGrid.setOpaque(false);

        kpiGrid.add(buildCard("River Water Level", riverLevelValue, Theme.ACCENT_BLUE));
        kpiGrid.add(buildCard("Rainfall Intensity", rainfallValue, Theme.ACCENT_DARK_BLUE));
        severityCard = buildCard("Flood Severity", severityValue, Theme.SAFE_GREEN);
        kpiGrid.add(severityCard);
        kpiGrid.add(buildCard("Flooded / Closed Roads", roadsStatusValue, Theme.WARNING_ORANGE));
        kpiGrid.add(buildCard("Affected Locations", affectedLocationsValue, Theme.DANGER_RED));
        kpiGrid.add(buildCard("Available Shelters", sheltersValue, Theme.SAFE_GREEN));
        kpiGrid.add(buildCard("Evacuation Distance", routeDistanceValue, Theme.ACCENT_BLUE));
        kpiGrid.add(buildCard("Est. Evacuation Time", routeTimeValue, Theme.ACCENT_CYAN));

        alertBannerPanel.setBackground(new Color(220, 252, 231));
        alertBannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.SAFE_GREEN, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        alertBannerLabel.setFont(Theme.FONT_BODY_BOLD);
        alertBannerLabel.setForeground(Theme.TEXT_PRIMARY);
        alertBannerPanel.add(alertBannerLabel, BorderLayout.CENTER);

        add(kpiGrid, BorderLayout.NORTH);
        add(alertBannerPanel, BorderLayout.SOUTH);

        alertLogArea.setEditable(false);
        alertLogArea.setFont(Theme.FONT_MONO);
        alertLogArea.setBackground(new Color(248, 250, 252));
        alertLogArea.setForeground(Theme.TEXT_PRIMARY);
        alertLogArea.setLineWrap(true);
        alertLogArea.setWrapStyleWord(true);
    }

    private JPanel buildCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(2, 2));
        card.setBackground(Theme.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 1, 1, 1, accentColor),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(Theme.FONT_SMALL);
        titleLbl.setForeground(Theme.TEXT_MUTED);

        valueLabel.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14));
        valueLabel.setForeground(Theme.TEXT_PRIMARY);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    public JPanel createAlertLogWidget() {
        JPanel container = Theme.createCardPanel();
        container.setLayout(new BorderLayout(6, 6));
        JLabel header = new JLabel("Emergency Alert & Warning Feed");
        header.setFont(Theme.FONT_SECTION);
        header.setForeground(Theme.TEXT_PRIMARY);
        container.add(header, BorderLayout.NORTH);
        container.add(new JScrollPane(alertLogArea), BorderLayout.CENTER);
        return container;
    }

    public void updateMetrics(FloodSimulation sim, RoadNetwork network, EvacuationRoute route, boolean emergencyNoRoute) {
        riverLevelValue.setText(String.format("%.2f m", sim.getCurrentRiverLevelMeters()));
        rainfallValue.setText(String.format("%.0f mm/hr", sim.getRainfallMmPerHr()));

        FloodSeverity sev = sim.getCurrentSeverity();
        severityValue.setText(sev.getLabel());
        Color sevColor = Theme.colorForSeverity(sev);
        severityValue.setForeground(sevColor);
        severityCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(3, 1, 1, 1, sevColor),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));

        int floodedCount = network.getFloodedPassableRoads().size();
        int closedCount = network.getClosedRoads().size();
        roadsStatusValue.setText(floodedCount + " Flooded / " + closedCount + " Closed");
        affectedLocationsValue.setText(network.getAffectedLocations().size() + " Areas");
        sheltersValue.setText(network.getAvailableShelters().size() + " / " + network.getAllShelters().size() + " Open");

        if (route != null) {
            routeDistanceValue.setText(String.format("%.2f km", route.getTotalDistanceKm()));
            routeTimeValue.setText(String.format("%.1f min", route.getEstimatedTimeMinutes()));
            routeTimeValue.setForeground(Theme.TEXT_PRIMARY);
        } else if (emergencyNoRoute) {
            routeDistanceValue.setText("N/A");
            routeTimeValue.setText("NO SAFE ROUTE");
            routeTimeValue.setForeground(Theme.DANGER_RED);
        } else {
            routeDistanceValue.setText("--");
            routeTimeValue.setText("--");
            routeTimeValue.setForeground(Theme.TEXT_PRIMARY);
        }

        updateBanner(sev, emergencyNoRoute, closedCount);
    }

    private void updateBanner(FloodSeverity sev, boolean emergencyNoRoute, int closedCount) {
        if (emergencyNoRoute) {
            setBannerStyle(new Color(254, 226, 226), Theme.DANGER_RED,
                    "EMERGENCY WARNING: No safe evacuation route is currently available from the selected location!");
        } else if (sev == FloodSeverity.CRITICAL || sev == FloodSeverity.HIGH_RISK) {
            setBannerStyle(new Color(254, 226, 226), Theme.DANGER_RED,
                    "HIGH FLOOD ALERT (" + sev.getLabel() + "): " + closedCount + " roads/bridges closed. Follow adaptive route immediately.");
        } else if (sev == FloodSeverity.MODERATE_RISK || closedCount > 0) {
            setBannerStyle(new Color(255, 237, 213), Theme.WARNING_ORANGE,
                    "FLOOD WARNING (" + sev.getLabel() + "): Low-lying segments impacted (" + closedCount + " closed). Adaptive routing active.");
        } else if (sev == FloodSeverity.LOW_RISK) {
            setBannerStyle(new Color(224, 242, 254), Theme.LOW_RISK_BLUE,
                    "ADVISORY (Low Risk): Minor water accumulation detected. Roads monitored.");
        } else {
            setBannerStyle(new Color(220, 252, 231), Theme.SAFE_GREEN,
                    "SAFE CONDITIONS: Normal water levels across the simulated Chikkodi-Sadalga network.");
        }
    }

    private void setBannerStyle(Color bg, Color border, String message) {
        alertBannerPanel.setBackground(bg);
        alertBannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        alertBannerLabel.setText(message);
    }

    public void appendAlert(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        String timestamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        alertLogArea.append("[" + timestamp + "] " + message + "\n");
        alertLogArea.setCaretPosition(alertLogArea.getDocument().getLength());
    }

    public void clearAlerts() {
        alertLogArea.setText("");
    }
}
