package com.floodsim.gui;

import com.floodsim.model.Hospital;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Displays Evacuation Shelters and Hospitals/Emergency Service Points,
 * with interactive controls to select shelters or test shelter capacity/closure scenarios.
 */
public class SheltersPanel extends JPanel {

    public interface ShelterActionListener {
        void onShelterStateUpdated(String alertMessage);
        void onTargetShelterSelected(Shelter shelter);
    }

    private final RoadNetwork network;
    private final DefaultTableModel shelterTableModel;
    private final DefaultTableModel hospitalTableModel;
    private final JTable shelterTable;
    private final Map<String, Integer> initialOccupancies = new HashMap<>();

    public SheltersPanel(RoadNetwork network, ShelterActionListener listener) {
        this.network = network;
        for (Shelter s : network.getAllShelters()) {
            initialOccupancies.put(s.getId(), s.getCurrentOccupancy());
        }

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_MAIN);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Shelters section
        JPanel sheltersCard = Theme.createCardPanel();
        sheltersCard.setLayout(new BorderLayout(8, 8));
        JLabel sTitle = new JLabel("Evacuation Shelters (Simulated Capacity & Flood Safety)");
        sTitle.setFont(Theme.FONT_TITLE);
        sTitle.setForeground(Theme.TEXT_PRIMARY);

        shelterTableModel = new DefaultTableModel(
                new String[]{"ID", "Shelter Name", "Elev (m)", "Water Depth (m)", "Capacity", "Occupancy", "Available Space", "Safety Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        shelterTable = new JTable(shelterTableModel);
        shelterTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        shelterTable.setRowHeight(26);
        shelterTable.setFont(Theme.FONT_BODY);
        shelterTable.getTableHeader().setFont(Theme.FONT_BODY_BOLD);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actionBar.setOpaque(false);
        JButton selectBtn = Theme.createActionButton("Use Selected Shelter for Evacuation", Theme.ACCENT_BLUE);
        JButton fullBtn = Theme.createActionButton("Simulate Shelter Full", Theme.WARNING_ORANGE);
        JButton toggleCloseBtn = Theme.createActionButton("Toggle Shelter Closed", Theme.DANGER_RED);
        JButton restoreBtn = Theme.createActionButton("Restore Shelter Defaults", Theme.SAFE_GREEN);

        actionBar.add(selectBtn);
        actionBar.add(fullBtn);
        actionBar.add(toggleCloseBtn);
        actionBar.add(restoreBtn);

        sheltersCard.add(sTitle, BorderLayout.NORTH);
        sheltersCard.add(new JScrollPane(shelterTable), BorderLayout.CENTER);
        sheltersCard.add(actionBar, BorderLayout.SOUTH);

        // Hospitals section
        JPanel hospitalsCard = Theme.createCardPanel();
        hospitalsCard.setLayout(new BorderLayout(8, 8));
        JLabel hTitle = new JLabel("Hospitals & Emergency Service Points (Simulated)");
        hTitle.setFont(Theme.FONT_TITLE);
        hTitle.setForeground(Theme.TEXT_PRIMARY);

        hospitalTableModel = new DefaultTableModel(
                new String[]{"ID", "Hospital / Facility Name", "Elev (m)", "Water Depth (m)", "Emergency Beds", "Services", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable hospitalTable = new JTable(hospitalTableModel);
        hospitalTable.setRowHeight(26);
        hospitalTable.setFont(Theme.FONT_BODY);
        hospitalTable.getTableHeader().setFont(Theme.FONT_BODY_BOLD);

        hospitalsCard.add(hTitle, BorderLayout.NORTH);
        hospitalsCard.add(new JScrollPane(hospitalTable), BorderLayout.CENTER);

        JPanel split = new JPanel(new GridLayout(2, 1, 12, 12));
        split.setOpaque(false);
        split.add(sheltersCard);
        split.add(hospitalsCard);

        add(split, BorderLayout.CENTER);

        selectBtn.addActionListener(e -> {
            Shelter selected = getSelectedShelter();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Please select a shelter row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            listener.onTargetShelterSelected(selected);
        });

        fullBtn.addActionListener(e -> {
            Shelter selected = getSelectedShelter();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Please select a shelter row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            selected.setCurrentOccupancy(selected.getCapacity());
            refresh();
            listener.onShelterStateUpdated("Shelter '" + selected.getName() + "' reached full capacity (0 spaces left).");
        });

        toggleCloseBtn.addActionListener(e -> {
            Shelter selected = getSelectedShelter();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Please select a shelter row first.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            selected.setManuallyClosed(!selected.isManuallyClosed());
            refresh();
            listener.onShelterStateUpdated("Shelter '" + selected.getName() + "' status updated to: " + selected.getSafetyStatusLabel());
        });

        restoreBtn.addActionListener(e -> {
            for (Shelter s : network.getAllShelters()) {
                s.setManuallyClosed(false);
                s.setCurrentOccupancy(initialOccupancies.getOrDefault(s.getId(), 0));
            }
            refresh();
            listener.onShelterStateUpdated("All shelter capacities and open/closed flags restored to defaults.");
        });

        refresh();
    }

    private Shelter getSelectedShelter() {
        int row = shelterTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        String id = (String) shelterTableModel.getValueAt(row, 0);
        return (Shelter) network.getLocation(id);
    }

    public void refresh() {
        shelterTableModel.setRowCount(0);
        List<Shelter> shelters = network.getAllShelters();
        for (Shelter s : shelters) {
            shelterTableModel.addRow(new Object[]{
                    s.getId(),
                    s.getName(),
                    String.format("%.1f", s.getElevationMeters()),
                    String.format("%.2f", s.getCurrentWaterDepth()),
                    s.getCapacity(),
                    s.getCurrentOccupancy(),
                    s.getAvailableSpace(),
                    s.getSafetyStatusLabel()
            });
        }

        hospitalTableModel.setRowCount(0);
        for (Hospital h : network.getAllHospitals()) {
            hospitalTableModel.addRow(new Object[]{
                    h.getId(),
                    h.getName(),
                    String.format("%.1f", h.getElevationMeters()),
                    String.format("%.2f", h.getCurrentWaterDepth()),
                    h.getEmergencyBeds(),
                    h.getEmergencyServices(),
                    h.getFacilityStatusSummary()
            });
        }
    }
}
