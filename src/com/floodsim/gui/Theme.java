package com.floodsim.gui;

import com.floodsim.model.FloodSeverity;
import com.floodsim.model.RoadStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

/**
 * Centralized disaster-management dashboard color palette, fonts, and Swing styling helpers.
 */
public final class Theme {

    private Theme() {
    }

    // Core layout colors
    public static final Color SIDEBAR_BG = new Color(15, 23, 42);        // Dark Navy (#0F172A)
    public static final Color SIDEBAR_HOVER = new Color(30, 41, 59);     // Slate 800
    public static final Color SIDEBAR_ACTIVE = new Color(30, 58, 138);   // Deep Blue
    public static final Color BG_MAIN = new Color(241, 245, 249);        // Light Slate (#F1F5F9)
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER_COLOR = new Color(203, 213, 225);

    // Accents
    public static final Color ACCENT_BLUE = new Color(37, 99, 235);
    public static final Color ACCENT_CYAN = new Color(6, 182, 212);
    public static final Color ACCENT_DARK_BLUE = new Color(14, 116, 144);

    // Text colors
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_MUTED = new Color(71, 85, 105);
    public static final Color TEXT_LIGHT = new Color(248, 250, 252);

    // Status / Semantic colors
    public static final Color SAFE_GREEN = new Color(22, 163, 74);
    public static final Color LOW_RISK_BLUE = new Color(2, 132, 199);
    public static final Color WARNING_ORANGE = new Color(234, 88, 12);
    public static final Color DANGER_RED = new Color(220, 38, 38);
    public static final Color CRITICAL_MAROON = new Color(153, 27, 27);
    public static final Color DISABLED_BG = new Color(203, 213, 225);
    public static final Color DISABLED_FG = new Color(100, 116, 139);

    // Fonts
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    public static Color colorForSeverity(FloodSeverity severity) {
        if (severity == null) {
            return SAFE_GREEN;
        }
        return switch (severity) {
            case SAFE -> SAFE_GREEN;
            case LOW_RISK -> LOW_RISK_BLUE;
            case MODERATE_RISK -> WARNING_ORANGE;
            case HIGH_RISK -> DANGER_RED;
            case CRITICAL -> CRITICAL_MAROON;
        };
    }

    public static Color colorForRoadStatus(RoadStatus status) {
        if (status == null) {
            return SAFE_GREEN;
        }
        return switch (status) {
            case SAFE -> SAFE_GREEN;
            case FLOODED -> WARNING_ORANGE;
            case CLOSED -> DANGER_RED;
        };
    }

    public static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        panel.setBorder(createCardBorder());
        return panel;
    }

    public static Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        );
    }

    public static JButton createActionButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setFont(FONT_BODY_BOLD);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        button.putClientProperty("activeBg", bgColor);
        return button;
    }

    public static void setButtonEnabledStyled(JButton button, boolean enabled) {
        button.setEnabled(enabled);
        Object stored = button.getClientProperty("activeBg");
        Color activeBg = (stored instanceof Color c) ? c : ACCENT_BLUE;
        if (enabled) {
            button.setBackground(activeBg);
            button.setForeground(Color.WHITE);
        } else {
            button.setBackground(DISABLED_BG);
            button.setForeground(DISABLED_FG);
        }
    }
}
