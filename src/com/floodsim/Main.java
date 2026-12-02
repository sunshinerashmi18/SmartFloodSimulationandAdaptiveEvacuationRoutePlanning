package com.floodsim;

import com.floodsim.data.DataManager;
import com.floodsim.gui.MainFrame;
import com.floodsim.network.RoadNetwork;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the Smart Flood Simulation and Adaptive Evacuation Route Planning application.
 * Loads schematic Chikkodi-Sadalga CSV data offline and launches the Java Swing GUI.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing Look and Feel
            }

            DataManager dataManager = new DataManager();
            try {
                RoadNetwork network = dataManager.loadNetwork(
                        DataManager.DEFAULT_LOCATIONS_CSV,
                        DataManager.DEFAULT_ROADS_CSV);
                MainFrame frame = new MainFrame(dataManager, network);
                frame.setVisible(true);
            } catch (DataManager.CsvLoadException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to load simulation CSV data:\n" + ex.getMessage()
                                + "\n\nPlease ensure 'data/locations.csv' and 'data/roads.csv' exist and are valid.",
                        "Startup Data Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
