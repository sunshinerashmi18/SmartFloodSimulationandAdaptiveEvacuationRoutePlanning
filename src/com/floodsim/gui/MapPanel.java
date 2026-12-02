package com.floodsim.gui;

import com.floodsim.model.Bridge;
import com.floodsim.model.FloodSeverity;
import com.floodsim.model.Hospital;
import com.floodsim.model.Location;
import com.floodsim.model.ResidentialArea;
import com.floodsim.model.Road;
import com.floodsim.model.RoadJunction;
import com.floodsim.model.RoadStatus;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;
import com.floodsim.routing.EvacuationRoute;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Interactive flood map container with a clean header bar, wrapping legend footer,
 * and spacious Graphics2D schematic map canvas.
 */
public class MapPanel extends JPanel {

    private final MapCanvas canvas;
    private boolean showAllJunctionNames = false;

    public MapPanel(RoadNetwork network) {
        setLayout(new BorderLayout(0, 6));
        setBackground(Color.WHITE);

        this.canvas = new MapCanvas(network);

        // Clean top header bar (never clips!)
        JPanel topBar = new JPanel(new BorderLayout(8, 0));
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));

        JLabel titleLbl = new JLabel("Chikkodi-Sadalga Schematic Flood Map (Simulated)");
        titleLbl.setFont(Theme.FONT_SECTION);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);

        JPanel rightOpts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightOpts.setOpaque(false);
        JLabel hintLbl = new JLabel("Click node: set Start/Shelter");
        hintLbl.setFont(Theme.FONT_SMALL);
        hintLbl.setForeground(Theme.TEXT_MUTED);

        JCheckBox junctionNamesChk = new JCheckBox("Junction Names");
        junctionNamesChk.setFont(Theme.FONT_SMALL);
        junctionNamesChk.setOpaque(false);
        junctionNamesChk.addActionListener(e -> {
            showAllJunctionNames = junctionNamesChk.isSelected();
            canvas.repaint();
        });

        rightOpts.add(hintLbl);
        rightOpts.add(junctionNamesChk);

        topBar.add(titleLbl, BorderLayout.WEST);
        topBar.add(rightOpts, BorderLayout.EAST);

        // Clean wrapping legend bar at bottom using native Icon (zero HTML truncation!)
        JPanel legendBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        legendBar.setBackground(new Color(248, 250, 252));
        legendBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240), 1, true),
                BorderFactory.createEmptyBorder(3, 8, 3, 8)));

        legendBar.add(makeLegendChip(Theme.SAFE_GREEN, "Safe Road"));
        legendBar.add(makeLegendChip(Theme.WARNING_ORANGE, "Flooded Road"));
        legendBar.add(makeLegendChip(Theme.DANGER_RED, "Closed / Bridge"));
        legendBar.add(makeLegendChip(Theme.ACCENT_BLUE, "Evac Route"));
        legendBar.add(makeLegendChip(new Color(59, 130, 246), "Residential"));
        legendBar.add(makeLegendChip(Theme.SAFE_GREEN, "Shelter"));
        legendBar.add(makeLegendChip(Theme.DANGER_RED, "Hospital"));

        add(topBar, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(legendBar, BorderLayout.SOUTH);
    }

    private JLabel makeLegendChip(Color color, String text) {
        JLabel lbl = new JLabel(text, new javax.swing.Icon() {
            @Override
            public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
                g.setColor(color);
                g.fillRoundRect(x, y, 10, 10, 3, 3);
            }
            @Override public int getIconWidth() { return 10; }
            @Override public int getIconHeight() { return 10; }
        }, JLabel.LEFT);
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.TEXT_PRIMARY);
        lbl.setIconTextGap(5);
        lbl.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        return lbl;
    }

    public void setOnLocationClicked(Consumer<Location> onLocationClicked) {
        canvas.setOnLocationClicked(onLocationClicked);
    }

    public void updateMapState(
            double currentRiverLevel,
            Location startLocation,
            Shelter targetShelter,
            EvacuationRoute activeRoute) {
        canvas.updateMapState(currentRiverLevel, startLocation, targetShelter, activeRoute);
    }

    private class MapCanvas extends JPanel {

        private static final double WORLD_WIDTH = 1000.0;
        private static final double WORLD_HEIGHT = 605.0;
        private static final int PADDING_X = 18;
        private static final int PADDING_Y = 16;

        private final RoadNetwork network;
        private double currentRiverLevel = 2.5;
        private Location startLocation;
        private Shelter targetShelter;
        private EvacuationRoute activeRoute;
        private Location hoveredLocation;
        private Consumer<Location> onLocationClicked;

        MapCanvas(RoadNetwork network) {
            this.network = network;
            setBackground(new Color(246, 250, 255));
            setPreferredSize(new Dimension(760, 480));
            setMinimumSize(new Dimension(520, 360));
            setToolTipText("");

            MouseAdapter mouseHandler = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    Location hit = findLocationAt(e.getPoint());
                    if (hit != hoveredLocation) {
                        hoveredLocation = hit;
                        repaint();
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    Location hit = findLocationAt(e.getPoint());
                    if (hit != null && onLocationClicked != null) {
                        onLocationClicked.accept(hit);
                    }
                }
            };
            addMouseMotionListener(mouseHandler);
            addMouseListener(mouseHandler);
        }

        void setOnLocationClicked(Consumer<Location> onLocationClicked) {
            this.onLocationClicked = onLocationClicked;
        }

        void updateMapState(
                double currentRiverLevel,
                Location startLocation,
                Shelter targetShelter,
                EvacuationRoute activeRoute) {
            this.currentRiverLevel = currentRiverLevel;
            this.startLocation = startLocation;
            this.targetShelter = targetShelter;
            this.activeRoute = activeRoute;
            repaint();
        }

        @Override
        public String getToolTipText(MouseEvent event) {
            Location loc = findLocationAt(event.getPoint());
            if (loc == null) {
                return null;
            }
            return String.format(
                    "<html><b>%s (%s)</b><br/>Type: %s<br/>Elevation: %.1fm | Water Depth: %.2fm<br/>Severity: %s<br/>%s</html>",
                    loc.getName(), loc.getId(), loc.getLocationType(),
                    loc.getElevationMeters(), loc.getCurrentWaterDepth(),
                    loc.getFloodSeverity(), loc.getRoleDescription());
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            double scale = computeScale();
            double offsetX = computeOffsetX(scale);
            double offsetY = computeOffsetY(scale);

            drawBackgroundGrid(g2, scale, offsetX, offsetY);
            drawSimulatedRivers(g2, scale, offsetX, offsetY);
            drawFloodZones(g2, scale, offsetX, offsetY);
            drawRoads(g2, scale, offsetX, offsetY);
            drawActiveRoute(g2, scale, offsetX, offsetY);
            drawLocations(g2, scale, offsetX, offsetY);

            g2.dispose();
        }

        private double computeScale() {
            double availW = Math.max(200, getWidth() - 2 * PADDING_X);
            double availH = Math.max(200, getHeight() - 2 * PADDING_Y);
            return Math.min(availW / WORLD_WIDTH, availH / WORLD_HEIGHT);
        }

        private double computeOffsetX(double scale) {
            return Math.max(PADDING_X, (getWidth() - WORLD_WIDTH * scale) / 2.0);
        }

        private double computeOffsetY(double scale) {
            return Math.max(PADDING_Y, (getHeight() - WORLD_HEIGHT * scale) / 2.0);
        }

        private int toScreenX(double worldX, double scale, double offsetX) {
            return (int) Math.round(offsetX + worldX * scale);
        }

        private int toScreenY(double worldY, double scale, double offsetY) {
            return (int) Math.round(offsetY + worldY * scale);
        }

        private Location findLocationAt(Point p) {
            double scale = computeScale();
            double offsetX = computeOffsetX(scale);
            double offsetY = computeOffsetY(scale);

            Location closest = null;
            double bestDist = 20.0;
            for (Location loc : network.getAllLocations()) {
                int sx = toScreenX(loc.getX(), scale, offsetX);
                int sy = toScreenY(loc.getY(), scale, offsetY);
                double d = Math.hypot(p.x - sx, p.y - sy);
                if (d <= bestDist) {
                    bestDist = d;
                    closest = loc;
                }
            }
            return closest;
        }

        private void drawBackgroundGrid(Graphics2D g2, double scale, double offsetX, double offsetY) {
            int w = (int) (WORLD_WIDTH * scale);
            int h = (int) (WORLD_HEIGHT * scale);
            g2.setColor(new Color(239, 246, 255));
            g2.fillRoundRect((int) offsetX - 10, (int) offsetY - 10, w + 20, h + 20, 14, 14);
            g2.setColor(new Color(226, 232, 240));
            g2.setStroke(new BasicStroke(1f));
            for (int gx = 100; gx < WORLD_WIDTH; gx += 100) {
                int sx = toScreenX(gx, scale, offsetX);
                g2.drawLine(sx, (int) offsetY, sx, (int) (offsetY + h));
            }
            for (int gy = 100; gy < WORLD_HEIGHT; gy += 100) {
                int sy = toScreenY(gy, scale, offsetY);
                g2.drawLine((int) offsetX, sy, (int) (offsetX + w), sy);
            }
        }

        private void drawSimulatedRivers(Graphics2D g2, double scale, double offsetX, double offsetY) {
            float riverWidth = (float) ((14.0 + Math.max(0.0, currentRiverLevel - 2.0) * 4.2) * scale);
            float floodplainWidth = riverWidth + (float) (Math.max(0.0, currentRiverLevel - 3.5) * 9.5 * scale);

            if (currentRiverLevel > 3.5) {
                g2.setColor(new Color(56, 189, 248, 50));
                g2.setStroke(new BasicStroke(floodplainWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                drawDudhgangaPath(g2, scale, offsetX, offsetY);
                drawVedgangaPath(g2, scale, offsetX, offsetY);
            }

            g2.setColor(new Color(59, 130, 246, 135));
            g2.setStroke(new BasicStroke(riverWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            drawDudhgangaPath(g2, scale, offsetX, offsetY);
            drawVedgangaPath(g2, scale, offsetX, offsetY);

            // Place river watermarks cleanly in open space
            g2.setFont(new Font("Segoe UI", Font.ITALIC | Font.BOLD, 10));
            g2.setColor(new Color(30, 64, 175, 190));
            g2.drawString("~ Dudhganga River (Sim)",
                    toScreenX(195, scale, offsetX), toScreenY(215, scale, offsetY));
            g2.drawString("~ Vedganga Tributary (Sim)",
                    toScreenX(205, scale, offsetX), toScreenY(438, scale, offsetY));
        }

        private void drawDudhgangaPath(Graphics2D g2, double scale, double offsetX, double offsetY) {
            GeneralPath path = new GeneralPath();
            path.moveTo(toScreenX(15, scale, offsetX), toScreenY(215, scale, offsetY));
            path.curveTo(
                    toScreenX(220, scale, offsetX), toScreenY(238, scale, offsetY),
                    toScreenX(470, scale, offsetX), toScreenY(248, scale, offsetY),
                    toScreenX(700, scale, offsetX), toScreenY(298, scale, offsetY)
            );
            path.curveTo(
                    toScreenX(800, scale, offsetX), toScreenY(270, scale, offsetY),
                    toScreenX(890, scale, offsetX), toScreenY(265, scale, offsetY),
                    toScreenX(980, scale, offsetX), toScreenY(250, scale, offsetY)
            );
            g2.draw(path);
        }

        private void drawVedgangaPath(Graphics2D g2, double scale, double offsetX, double offsetY) {
            GeneralPath path = new GeneralPath();
            path.moveTo(toScreenX(70, scale, offsetX), toScreenY(418, scale, offsetY));
            path.curveTo(
                    toScreenX(250, scale, offsetX), toScreenY(422, scale, offsetY),
                    toScreenX(470, scale, offsetX), toScreenY(400, scale, offsetY),
                    toScreenX(700, scale, offsetX), toScreenY(298, scale, offsetY)
            );
            g2.draw(path);
        }

        private void drawFloodZones(Graphics2D g2, double scale, double offsetX, double offsetY) {
            for (Location loc : network.getAllLocations()) {
                if (!loc.isFlooded()) {
                    continue;
                }
                int sx = toScreenX(loc.getX(), scale, offsetX);
                int sy = toScreenY(loc.getY(), scale, offsetY);
                double depth = loc.getCurrentWaterDepth();
                int radius = (int) Math.round((22 + Math.min(34, depth * 11.0)) * scale);

                Color base = Theme.colorForSeverity(loc.getFloodSeverity());
                g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 52));
                g2.fillOval(sx - radius, sy - radius, radius * 2, radius * 2);
                g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 125));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawOval(sx - radius, sy - radius, radius * 2, radius * 2);
            }
        }

        private void drawRoads(Graphics2D g2, double scale, double offsetX, double offsetY) {
            Stroke solidRoad = new BasicStroke(2.6f);
            Stroke bridgeOuter = new BasicStroke(6.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
            Stroke dashedClosed = new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10.0f, new float[]{6.0f, 5.0f}, 0.0f);
            Stroke dashedFlooded = new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10.0f, new float[]{8.0f, 4.0f}, 0.0f);

            for (Road road : network.getAllRoads()) {
                int x1 = toScreenX(road.getStartLocation().getX(), scale, offsetX);
                int y1 = toScreenY(road.getStartLocation().getY(), scale, offsetY);
                int x2 = toScreenX(road.getEndLocation().getX(), scale, offsetX);
                int y2 = toScreenY(road.getEndLocation().getY(), scale, offsetY);

                Color color = Theme.colorForRoadStatus(road.getStatus());

                if (road instanceof Bridge) {
                    g2.setColor(new Color(30, 41, 59, 110));
                    g2.setStroke(bridgeOuter);
                    g2.drawLine(x1, y1, x2, y2);
                }

                if (road.getStatus() == RoadStatus.CLOSED) {
                    g2.setColor(color);
                    g2.setStroke(dashedClosed);
                } else if (road.getStatus() == RoadStatus.FLOODED) {
                    g2.setColor(color);
                    g2.setStroke(dashedFlooded);
                } else {
                    g2.setColor(color);
                    g2.setStroke(solidRoad);
                }
                g2.drawLine(x1, y1, x2, y2);

                int mx = (x1 + x2) / 2;
                int my = (y1 + y2) / 2;
                if (road instanceof Bridge) {
                    g2.setColor(Color.WHITE);
                    g2.fillRect(mx - 8, my - 6, 16, 12);
                    g2.setColor(road.getStatus() == RoadStatus.CLOSED ? Theme.DANGER_RED : Theme.TEXT_PRIMARY);
                    g2.setStroke(new BasicStroke(1.1f));
                    g2.drawRect(mx - 8, my - 6, 16, 12);
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 8));
                    g2.drawString("BR", mx - 5, my + 3);
                }

                if (road.getStatus() == RoadStatus.CLOSED) {
                    g2.setColor(Theme.DANGER_RED);
                    g2.setStroke(new BasicStroke(2.0f));
                    int r = 5;
                    g2.drawLine(mx - r, my - r, mx + r, my + r);
                    g2.drawLine(mx - r, my + r, mx + r, my - r);
                }
            }
        }

        private void drawActiveRoute(Graphics2D g2, double scale, double offsetX, double offsetY) {
            if (activeRoute == null || activeRoute.getRoadSegments().isEmpty()) {
                return;
            }
            List<Location> nodes = activeRoute.getLocations();
            for (int i = 0; i < nodes.size() - 1; i++) {
                Location a = nodes.get(i);
                Location b = nodes.get(i + 1);
                int x1 = toScreenX(a.getX(), scale, offsetX);
                int y1 = toScreenY(a.getY(), scale, offsetY);
                int x2 = toScreenX(b.getX(), scale, offsetX);
                int y2 = toScreenY(b.getY(), scale, offsetY);

                g2.setColor(new Color(6, 182, 212, 110));
                g2.setStroke(new BasicStroke(10.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Double(x1, y1, x2, y2));

                g2.setColor(Theme.ACCENT_BLUE);
                g2.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Double(x1, y1, x2, y2));

                drawArrowHead(g2, x1, y1, x2, y2);
            }
        }

        private void drawArrowHead(Graphics2D g2, int x1, int y1, int x2, int y2) {
            double angle = Math.atan2(y2 - y1, x2 - x1);
            int mx = (int) (x1 + 0.62 * (x2 - x1));
            int my = (int) (y1 + 0.62 * (y2 - y1));
            int size = 10;

            Polygon arrow = new Polygon();
            arrow.addPoint(mx, my);
            arrow.addPoint((int) (mx - size * Math.cos(angle - Math.PI / 6)),
                    (int) (my - size * Math.sin(angle - Math.PI / 6)));
            arrow.addPoint((int) (mx - size * Math.cos(angle + Math.PI / 6)),
                    (int) (my - size * Math.sin(angle + Math.PI / 6)));
            g2.setColor(Theme.ACCENT_DARK_BLUE);
            g2.fill(arrow);
        }

        private void drawLocations(Graphics2D g2, double scale, double offsetX, double offsetY) {
            Set<String> routeIds = new HashSet<>();
            if (activeRoute != null) {
                for (Location l : activeRoute.getLocations()) {
                    routeIds.add(l.getId());
                }
            }

            for (Location loc : network.getAllLocations()) {
                int sx = toScreenX(loc.getX(), scale, offsetX);
                int sy = toScreenY(loc.getY(), scale, offsetY);

                boolean isStart = loc.equals(startLocation);
                boolean isRouteEnd = (activeRoute != null && loc.equals(activeRoute.getDestination()))
                        || loc.equals(targetShelter);
                boolean isHovered = loc.equals(hoveredLocation);

                if (isStart) {
                    g2.setColor(new Color(6, 182, 212, 95));
                    g2.fillOval(sx - 17, sy - 17, 34, 34);
                    g2.setColor(Theme.ACCENT_DARK_BLUE);
                    g2.setStroke(new BasicStroke(2.4f));
                    g2.drawOval(sx - 15, sy - 15, 30, 30);
                } else if (isRouteEnd) {
                    g2.setColor(new Color(22, 163, 74, 85));
                    g2.fillOval(sx - 17, sy - 17, 34, 34);
                    g2.setColor(Theme.SAFE_GREEN);
                    g2.setStroke(new BasicStroke(2.4f));
                    g2.drawOval(sx - 15, sy - 15, 30, 30);
                } else if (isHovered) {
                    g2.setColor(new Color(37, 99, 235, 70));
                    g2.fillOval(sx - 14, sy - 14, 28, 28);
                }

                if (loc instanceof Shelter shelter) {
                    Color fill = shelter.isAvailable() ? Theme.SAFE_GREEN : Theme.DANGER_RED;
                    Polygon shield = new Polygon(
                            new int[]{sx, sx + 11, sx + 8, sx - 8, sx - 11},
                            new int[]{sy - 11, sy - 3, sy + 10, sy + 10, sy - 3},
                            5);
                    g2.setColor(fill);
                    g2.fill(shield);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(shield);
                } else if (loc instanceof Hospital hospital) {
                    Color fill = hospital.isOperational() ? Theme.DANGER_RED : Theme.WARNING_ORANGE;
                    g2.setColor(Color.WHITE);
                    g2.fillRoundRect(sx - 9, sy - 9, 18, 18, 4, 4);
                    g2.setColor(fill);
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawRoundRect(sx - 9, sy - 9, 18, 18, 4, 4);
                    g2.fillRect(sx - 2, sy - 5, 4, 10);
                    g2.fillRect(sx - 5, sy - 2, 10, 4);
                } else if (loc instanceof ResidentialArea) {
                    Color fill = loc.getFloodSeverity() == FloodSeverity.SAFE
                            ? new Color(59, 130, 246)
                            : Theme.colorForSeverity(loc.getFloodSeverity());
                    g2.setColor(fill);
                    g2.fillOval(sx - 8, sy - 8, 16, 16);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawOval(sx - 8, sy - 8, 16, 16);
                } else {
                    Color fill = loc.isFlooded()
                            ? Theme.colorForSeverity(loc.getFloodSeverity())
                            : (routeIds.contains(loc.getId()) ? Theme.ACCENT_BLUE : new Color(100, 116, 139));
                    g2.setColor(fill);
                    g2.fillOval(sx - 5, sy - 5, 10, 10);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(1.3f));
                    g2.drawOval(sx - 5, sy - 5, 10, 10);
                }

                // Clean, non-cluttered label
                String label = buildMapLabel(loc);
                boolean bold = (loc instanceof Shelter) || (loc instanceof ResidentialArea);
                g2.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, 10));
                FontMetrics fm = g2.getFontMetrics();
                int labelW = fm.stringWidth(label);
                int lx = sx - labelW / 2;
                int ly = sy + 20;

                g2.setColor(new Color(255, 255, 255, 225));
                g2.fillRoundRect(lx - 3, ly - 10, labelW + 6, 13, 4, 4);
                g2.setColor(Theme.TEXT_PRIMARY);
                g2.drawString(label, lx, ly);

                if (isStart) {
                    drawTag(g2, sx, sy - 18, "START", Theme.ACCENT_DARK_BLUE);
                } else if (isRouteEnd) {
                    drawTag(g2, sx, sy - 18, "SHELTER", Theme.SAFE_GREEN);
                }
            }
        }

        private String buildMapLabel(Location loc) {
            if (loc instanceof RoadJunction && !showAllJunctionNames) {
                return loc.getId();
            }
            String clean = loc.getName().replace("(Simulated)", "").trim();
            String firstWord = clean.split("\\s+")[0];
            if (loc instanceof Shelter) {
                return loc.getId() + " " + firstWord + " Camp";
            }
            if (loc instanceof Hospital) {
                return loc.getId() + " " + firstWord + " Hosp";
            }
            if (loc instanceof ResidentialArea) {
                return loc.getId() + " " + firstWord;
            }
            if (clean.length() > 14) {
                return loc.getId() + " " + clean.substring(0, 13) + ".";
            }
            return loc.getId() + " " + clean;
        }

        private void drawTag(Graphics2D g2, int cx, int cy, String text, Color bg) {
            g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(text) + 10;
            g2.setColor(bg);
            g2.fillRoundRect(cx - w / 2, cy - 11, w, 14, 6, 6);
            g2.setColor(Color.WHITE);
            g2.drawString(text, cx - w / 2 + 5, cy - 1);
        }
    }
}
