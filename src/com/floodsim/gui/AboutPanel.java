package com.floodsim.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;

/**
 * Displays educational project overview, Chikkodi-Sadalga disclaimer,
 * OOP architecture summary, and algorithm explanation.
 */
public class AboutPanel extends JPanel {

    public AboutPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_MAIN);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel card = Theme.createCardPanel();
        card.setLayout(new BorderLayout(10, 10));

        JLabel title = new JLabel("About This OOP Semester Project");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        JTextArea info = new JTextArea();
        info.setEditable(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setFont(Theme.FONT_BODY);
        info.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        info.setText(
                "SMART FLOOD SIMULATION AND ADAPTIVE EVACUATION ROUTE PLANNING\n"
                + "Demonstration Region: Chikkodi-Sadalga Region, Belagavi District, Karnataka, India\n\n"
                + "1. EDUCATIONAL PURPOSE & DISCLAIMER\n"
                + "This desktop Java application is an academic OOP simulation and decision-support prototype. "
                + "Inspired by the Upper Krishna basin flood-prone zones around Sadalga and Chikkodi referenced in the "
                + "Karnataka State Flood Risk Management Action Plan, it demonstrates how rising floodwater impacts roads, "
                + "bridges, settlements, and evacuation routes. All coordinates, road lengths, elevations, and shelter "
                + "capacities in data/locations.csv and data/roads.csv are ILLUSTRATIVE SIMULATED DATA for offline learning. "
                + "This tool is NOT an official emergency navigation system and does NOT represent real-time flood data.\n\n"
                + "2. OBJECT-ORIENTED PROGRAMMING CONCEPTS DEMONSTRATED\n"
                + "• Encapsulation: Private fields with validated getters/setters in Location, Road, Shelter, FloodSimulation.\n"
                + "• Inheritance: Location -> ResidentialArea, Shelter, Hospital, RoadJunction; Road -> Bridge.\n"
                + "• Abstraction: Abstract class Location; interfaces Floodable, EmergencyFacility, RouteStrategy.\n"
                + "• Polymorphism: Overridden updateFloodStatus() in Bridge vs Road and Location subclasses; "
                + "dynamic dispatch via RouteStrategy (DijkstraRoutePlanner vs AStarRoutePlanner).\n"
                + "• Composition: RoadNetwork contains Locations and Roads; EvacuationManager uses RoutePlanner; "
                + "FloodSimulation uses FloodModel and RoadNetwork.\n\n"
                + "3. FLOOD CLASSIFICATION THRESHOLDS (DETERMINISTIC)\n"
                + "• Safe: 0.00 m depth\n"
                + "• Low Risk: 0.01 m - 0.50 m\n"
                + "• Moderate Risk: 0.51 m - 1.20 m\n"
                + "• High Risk: 1.21 m - 2.20 m\n"
                + "• Critical: > 2.20 m\n\n"
                + "4. ADAPTIVE ROUTE PLANNING\n"
                + "Dijkstra's algorithm minimizes travel time + flood risk penalty across open edges and strictly "
                + "excludes CLOSED roads and unsafe bridges. Whenever simulated water level changes, EvacuationManager "
                + "re-evaluates active routes and shelters and automatically reroutes to safer paths or shelters."
        );

        card.add(title, BorderLayout.NORTH);
        card.add(new JScrollPane(info), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }
}
