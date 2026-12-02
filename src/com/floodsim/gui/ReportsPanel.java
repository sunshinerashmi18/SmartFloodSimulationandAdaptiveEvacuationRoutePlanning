package com.floodsim.gui;

import com.floodsim.data.DataManager;
import com.floodsim.data.SimulationReport;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.util.function.Supplier;

/**
 * Displays the live simulation report and allows saving it as .txt or .csv.
 */
public class ReportsPanel extends JPanel {

    private final JTextArea reportPreviewArea;
    private final DataManager dataManager;
    private final Supplier<SimulationReport> reportSupplier;
    private SimulationReport latestReport;

    public ReportsPanel(DataManager dataManager, Supplier<SimulationReport> reportSupplier) {
        this.dataManager = dataManager;
        this.reportSupplier = reportSupplier;

        setLayout(new BorderLayout(10, 10));
        setBackground(Theme.BG_MAIN);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel card = Theme.createCardPanel();
        card.setLayout(new BorderLayout(10, 10));

        JLabel title = new JLabel("Simulation & Evacuation Report Generator");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonBar.setOpaque(false);
        JButton refreshBtn = Theme.createActionButton("Refresh Report", Theme.ACCENT_BLUE);
        JButton saveTxtBtn = Theme.createActionButton("Save Report (.txt)", Theme.SAFE_GREEN);
        JButton saveCsvBtn = Theme.createActionButton("Export Report (.csv)", Theme.ACCENT_DARK_BLUE);
        buttonBar.add(refreshBtn);
        buttonBar.add(saveTxtBtn);
        buttonBar.add(saveCsvBtn);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(buttonBar, BorderLayout.EAST);

        reportPreviewArea = new JTextArea();
        reportPreviewArea.setEditable(false);
        reportPreviewArea.setFont(Theme.FONT_MONO);
        reportPreviewArea.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        card.add(header, BorderLayout.NORTH);
        card.add(new JScrollPane(reportPreviewArea), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        refreshBtn.addActionListener(e -> refreshReport());
        saveTxtBtn.addActionListener(e -> exportReport(false));
        saveCsvBtn.addActionListener(e -> exportReport(true));
    }

    public void refreshReport() {
        latestReport = reportSupplier.get();
        reportPreviewArea.setText(latestReport.toTextReport());
        reportPreviewArea.setCaretPosition(0);
    }

    private void exportReport(boolean asCsv) {
        refreshReport();
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle(asCsv ? "Export Simulation Report as CSV" : "Save Simulation Report as Text");
        String ext = asCsv ? "csv" : "txt";
        chooser.setSelectedFile(new File("flood_simulation_report." + ext));
        chooser.setFileFilter(new FileNameExtensionFilter(asCsv ? "CSV Files (*.csv)" : "Text Files (*.txt)", ext));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith("." + ext)) {
                target = new File(target.getAbsolutePath() + "." + ext);
            }
            try {
                String content = asCsv ? latestReport.toCsvReport() : latestReport.toTextReport();
                dataManager.saveTextFile(target, content);
                JOptionPane.showMessageDialog(this,
                        "Report saved successfully to:\n" + target.getAbsolutePath(),
                        "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Failed to save report: " + ex.getMessage(),
                        "File Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
