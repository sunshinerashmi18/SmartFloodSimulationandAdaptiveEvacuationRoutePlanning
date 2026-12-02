package com.floodsim.gui;

import com.floodsim.simulation.FloodModel;
import com.floodsim.simulation.FloodSimulation;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Interactive control panel for adjusting rainfall intensity, river water level,
 * flood severity scenario, simulation duration, and playback actions.
 */
public class SimulationControlPanel extends JPanel {

    public interface SimulationListener {
        void onParametersChanged();
        void onStartClicked();
        void onPauseClicked();
        void onResetClicked();
        void onAdvanceFloodClicked();
        void onDirectRiverLevelChanged(double newLevel);
    }

    private final JSlider rainfallSlider;
    private final JTextField rainfallField;
    private final JSlider initialRiverSlider;
    private final JLabel initialRiverValueLabel;
    private final JSlider liveRiverSlider;
    private final JLabel liveRiverValueLabel;
    private final JComboBox<FloodSimulation.SeverityScenario> scenarioCombo;
    private final JSpinner durationSpinner;
    private final JProgressBar progressBar;

    private final JButton startBtn;
    private final JButton pauseBtn;
    private final JButton resetBtn;
    private final JButton advanceBtn;

    private boolean updatingProgrammatically = false;

    public SimulationControlPanel(FloodSimulation simulation, SimulationListener listener) {
        setLayout(new BorderLayout(6, 8));
        setBackground(Theme.CARD_BG);
        setBorder(Theme.createCardBorder());

        JLabel title = new JLabel("Flood Simulation Controls");
        title.setFont(Theme.FONT_SECTION);
        title.setForeground(Theme.TEXT_PRIMARY);
        add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(1, 2, 1, 2);

        // Row 0: Rainfall label + text input + Set button
        rainfallField = new JTextField(String.valueOf((int) simulation.getRainfallMmPerHr()), 4);
        JButton applyRainBtn = Theme.createActionButton("Set", Theme.ACCENT_BLUE);
        applyRainBtn.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));

        JPanel rainInput = new JPanel();
        rainInput.setOpaque(false);
        rainInput.add(rainfallField);
        rainInput.add(applyRainBtn);

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.6;
        form.add(makeFieldLabel("Rainfall (mm/hr):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.4;
        form.add(rainInput, gbc);

        // Row 1: Rainfall slider
        rainfallSlider = new JSlider(0, (int) FloodModel.MAX_RAINFALL_MM_HR, (int) simulation.getRainfallMmPerHr());
        rainfallSlider.setOpaque(false);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2; gbc.weightx = 1.0;
        form.add(rainfallSlider, gbc);

        // Row 2: Initial River Level label + value
        initialRiverValueLabel = new JLabel(String.format("%.1f m", simulation.getInitialRiverLevelMeters()));
        initialRiverValueLabel.setFont(Theme.FONT_BODY_BOLD);
        gbc.gridwidth = 1; gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.7;
        form.add(makeFieldLabel("Initial River Level:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.3;
        form.add(initialRiverValueLabel, gbc);

        // Row 3: Initial River slider
        initialRiverSlider = new JSlider(0, 120, (int) Math.round(simulation.getInitialRiverLevelMeters() * 10));
        initialRiverSlider.setOpaque(false);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.weightx = 1.0;
        form.add(initialRiverSlider, gbc);

        // Row 4: Live River Override label + value
        liveRiverValueLabel = new JLabel(String.format("%.1f m", simulation.getCurrentRiverLevelMeters()));
        liveRiverValueLabel.setFont(Theme.FONT_BODY_BOLD);
        liveRiverValueLabel.setForeground(Theme.ACCENT_BLUE);
        gbc.gridwidth = 1; gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0.7;
        form.add(makeFieldLabel("Live River Level Override:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.3;
        form.add(liveRiverValueLabel, gbc);

        // Row 5: Live River slider
        liveRiverSlider = new JSlider(0, 120, (int) Math.round(simulation.getCurrentRiverLevelMeters() * 10));
        liveRiverSlider.setOpaque(false);
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.weightx = 1.0;
        form.add(liveRiverSlider, gbc);

        // Row 6 & 7: Scenario & Duration
        scenarioCombo = new JComboBox<>(FloodSimulation.SeverityScenario.values());
        scenarioCombo.setSelectedItem(simulation.getSeverityScenario());
        durationSpinner = new JSpinner(new SpinnerNumberModel(simulation.getDurationHours(), 1, 48, 1));

        gbc.gridwidth = 1; gbc.gridx = 0; gbc.gridy = 6; gbc.weightx = 0.45;
        form.add(makeFieldLabel("Flood Scenario:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.55;
        form.add(scenarioCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 7; gbc.weightx = 0.45;
        form.add(makeFieldLabel("Duration (hours):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.55;
        form.add(durationSpinner, gbc);

        // Row 8: Progress bar
        progressBar = new JProgressBar(0, simulation.getDurationHours() * 10);
        progressBar.setStringPainted(true);
        progressBar.setString("Elapsed: 0.0 / " + simulation.getDurationHours() + " hrs");
        gbc.gridx = 0; gbc.gridy = 8; gbc.gridwidth = 2; gbc.insets = new Insets(6, 2, 2, 2);
        form.add(progressBar, gbc);

        // Buttons
        JPanel buttons = new JPanel(new GridLayout(2, 2, 6, 6));
        buttons.setOpaque(false);
        startBtn = Theme.createActionButton("Start Simulation", Theme.SAFE_GREEN);
        pauseBtn = Theme.createActionButton("Pause", Theme.WARNING_ORANGE);
        Theme.setButtonEnabledStyled(pauseBtn, false);
        advanceBtn = Theme.createActionButton("Advance (+0.5m)", Theme.ACCENT_BLUE);
        resetBtn = Theme.createActionButton("Reset", new Color(71, 85, 105));

        buttons.add(startBtn);
        buttons.add(pauseBtn);
        buttons.add(advanceBtn);
        buttons.add(resetBtn);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        // Listeners
        rainfallSlider.addChangeListener(e -> {
            if (updatingProgrammatically) return;
            double val = rainfallSlider.getValue();
            rainfallField.setText(String.valueOf((int) val));
            simulation.setRainfallMmPerHr(val);
            listener.onParametersChanged();
        });

        applyRainBtn.addActionListener(e -> {
            try {
                double val = Double.parseDouble(rainfallField.getText().trim());
                FloodModel.validateRainfall(val);
                updatingProgrammatically = true;
                rainfallSlider.setValue((int) Math.round(val));
                updatingProgrammatically = false;
                simulation.setRainfallMmPerHr(val);
                listener.onParametersChanged();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Invalid rainfall value. Enter a number between 0 and 250 mm/hr.",
                        "Input Validation Error", JOptionPane.ERROR_MESSAGE);
                rainfallField.setText(String.valueOf((int) simulation.getRainfallMmPerHr()));
            }
        });

        initialRiverSlider.addChangeListener(e -> {
            if (updatingProgrammatically) return;
            double level = initialRiverSlider.getValue() / 10.0;
            initialRiverValueLabel.setText(String.format("%.1f m", level));
            simulation.setInitialRiverLevelMeters(level);
            listener.onParametersChanged();
        });

        liveRiverSlider.addChangeListener(e -> {
            if (updatingProgrammatically) return;
            double level = liveRiverSlider.getValue() / 10.0;
            liveRiverValueLabel.setText(String.format("%.1f m", level));
            listener.onDirectRiverLevelChanged(level);
        });

        scenarioCombo.addActionListener(e -> {
            if (updatingProgrammatically) return;
            FloodSimulation.SeverityScenario selected =
                    (FloodSimulation.SeverityScenario) scenarioCombo.getSelectedItem();
            if (selected != null) {
                simulation.setSeverityScenario(selected);
                listener.onParametersChanged();
            }
        });

        durationSpinner.addChangeListener(e -> {
            if (updatingProgrammatically) return;
            int hrs = (Integer) durationSpinner.getValue();
            simulation.setDurationHours(hrs);
            progressBar.setMaximum(hrs * 10);
            syncFromSimulation(simulation);
        });

        startBtn.addActionListener(e -> listener.onStartClicked());
        pauseBtn.addActionListener(e -> listener.onPauseClicked());
        resetBtn.addActionListener(e -> listener.onResetClicked());
        advanceBtn.addActionListener(e -> listener.onAdvanceFloodClicked());

        setPreferredSize(new Dimension(320, 336));
        setMinimumSize(new Dimension(280, 320));
    }

    private JLabel makeFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(Theme.FONT_BODY);
        lbl.setForeground(Theme.TEXT_PRIMARY);
        return lbl;
    }

    public void syncFromSimulation(FloodSimulation simulation) {
        updatingProgrammatically = true;
        try {
            rainfallSlider.setValue((int) Math.round(simulation.getRainfallMmPerHr()));
            rainfallField.setText(String.valueOf((int) Math.round(simulation.getRainfallMmPerHr())));
            initialRiverSlider.setValue((int) Math.round(simulation.getInitialRiverLevelMeters() * 10));
            initialRiverValueLabel.setText(String.format("%.1f m", simulation.getInitialRiverLevelMeters()));
            liveRiverSlider.setValue((int) Math.round(simulation.getCurrentRiverLevelMeters() * 10));
            liveRiverValueLabel.setText(String.format("%.1f m", simulation.getCurrentRiverLevelMeters()));
            scenarioCombo.setSelectedItem(simulation.getSeverityScenario());
            durationSpinner.setValue(simulation.getDurationHours());

            progressBar.setMaximum(simulation.getDurationHours() * 10);
            progressBar.setValue((int) Math.round(simulation.getElapsedHours() * 10));
            progressBar.setString(String.format("Elapsed: %.1f / %d hrs",
                    simulation.getElapsedHours(), simulation.getDurationHours()));

            Theme.setButtonEnabledStyled(startBtn, !simulation.isRunning());
            Theme.setButtonEnabledStyled(pauseBtn, simulation.isRunning());
        } finally {
            updatingProgrammatically = false;
        }
    }
}
