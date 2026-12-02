package com.floodsim.routing;

import com.floodsim.model.Location;
import com.floodsim.model.Shelter;
import com.floodsim.network.RoadNetwork;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages evacuation requests, shelter selection, and adaptive route replanning
 * whenever flood conditions change.
 */
public class EvacuationManager {

    public static class ReplanResult {
        private final EvacuationRoute route;
        private final boolean routeChanged;
        private final boolean shelterChanged;
        private final boolean emergencyNoRoute;
        private final List<String> alerts;

        public ReplanResult(
                EvacuationRoute route,
                boolean routeChanged,
                boolean shelterChanged,
                boolean emergencyNoRoute,
                List<String> alerts) {
            this.route = route;
            this.routeChanged = routeChanged;
            this.shelterChanged = shelterChanged;
            this.emergencyNoRoute = emergencyNoRoute;
            this.alerts = Collections.unmodifiableList(alerts);
        }

        public EvacuationRoute getRoute() {
            return route;
        }

        public boolean isRouteChanged() {
            return routeChanged;
        }

        public boolean isShelterChanged() {
            return shelterChanged;
        }

        public boolean isEmergencyNoRoute() {
            return emergencyNoRoute;
        }

        public List<String> getAlerts() {
            return alerts;
        }
    }

    private final RoadNetwork network;
    private final RoutePlanner routePlanner;

    private Location startLocation;
    private Shelter preferredShelter; // null means Auto (Nearest Safe Shelter)
    private EvacuationRoute activeRoute;

    public EvacuationManager(RoadNetwork network, RoutePlanner routePlanner) {
        if (network == null || routePlanner == null) {
            throw new IllegalArgumentException("RoadNetwork and RoutePlanner cannot be null.");
        }
        this.network = network;
        this.routePlanner = routePlanner;
    }

    /**
     * Explicit route calculation triggered by the user.
     */
    public ReplanResult planEvacuation(Location start, Shelter shelterOrNullForAuto) {
        if (start == null) {
            throw new IllegalArgumentException("Please select a starting location first.");
        }
        this.startLocation = start;
        this.preferredShelter = shelterOrNullForAuto;

        List<String> alerts = new ArrayList<>();

        if (shelterOrNullForAuto != null) {
            if (!shelterOrNullForAuto.isAvailable()) {
                alerts.add("Selected shelter '" + shelterOrNullForAuto.getName()
                        + "' is unavailable (" + shelterOrNullForAuto.getSafetyStatusLabel() + ").");
                EvacuationRoute fallback = routePlanner.findNearestSafeShelterRoute(network, start);
                if (fallback != null) {
                    this.activeRoute = fallback;
                    alerts.add("Alternative safe shelter recommended: " + fallback.getDestination().getName());
                    return new ReplanResult(fallback, true, true, false, alerts);
                } else {
                    this.activeRoute = null;
                    alerts.add("No safe route is currently available.");
                    return new ReplanResult(null, true, false, true, alerts);
                }
            }

            EvacuationRoute route = routePlanner.findSafeRoute(network, start, shelterOrNullForAuto);
            if (route != null) {
                this.activeRoute = route;
                alerts.add("Evacuation route calculated to " + shelterOrNullForAuto.getName()
                        + " (" + String.format("%.2f km, %.1f min", route.getTotalDistanceKm(), route.getEstimatedTimeMinutes()) + ").");
                return new ReplanResult(route, true, false, false, alerts);
            } else {
                alerts.add("All roads to '" + shelterOrNullForAuto.getName() + "' are closed.");
                EvacuationRoute fallback = routePlanner.findNearestSafeShelterRoute(network, start);
                if (fallback != null) {
                    this.activeRoute = fallback;
                    alerts.add("Alternative evacuation route calculated to " + fallback.getDestination().getName());
                    return new ReplanResult(fallback, true, true, false, alerts);
                }
                this.activeRoute = null;
                alerts.add("No safe route is currently available.");
                return new ReplanResult(null, true, false, true, alerts);
            }
        } else {
            EvacuationRoute route = routePlanner.findNearestSafeShelterRoute(network, start);
            if (route != null) {
                this.activeRoute = route;
                alerts.add("Nearest safe shelter route calculated: " + route.getDestination().getName()
                        + " (" + String.format("%.2f km, %.1f min", route.getTotalDistanceKm(), route.getEstimatedTimeMinutes()) + ").");
                return new ReplanResult(route, true, false, false, alerts);
            } else {
                this.activeRoute = null;
                alerts.add("No safe route is currently available.");
                return new ReplanResult(null, true, false, true, alerts);
            }
        }
    }

    /**
     * Adaptive route replanning called whenever the flood level changes.
     * Detects if the previous route or target shelter became unsafe and automatically reroutes.
     */
    public ReplanResult evaluateAndReplanOnFloodChange() {
        if (startLocation == null) {
            return new ReplanResult(null, false, false, false, List.of());
        }

        List<String> alerts = new ArrayList<>();
        EvacuationRoute previousRoute = this.activeRoute;
        boolean hadPreviousRoute = (previousRoute != null);
        boolean previousWasUnsafe = hadPreviousRoute && !previousRoute.isSafeNow();

        if (previousWasUnsafe) {
            alerts.add("Current evacuation route is no longer safe.");
        }

        EvacuationRoute newRoute = null;
        boolean shelterChanged = false;

        if (preferredShelter != null) {
            if (preferredShelter.isAvailable()) {
                newRoute = routePlanner.findSafeRoute(network, startLocation, preferredShelter);
                if (newRoute == null) {
                    alerts.add("All roads to selected shelter '" + preferredShelter.getName() + "' are closed.");
                }
            } else {
                alerts.add("Selected shelter '" + preferredShelter.getName()
                        + "' became unsafe/unavailable (" + preferredShelter.getSafetyStatusLabel() + ").");
            }

            if (newRoute == null) {
                newRoute = routePlanner.findNearestSafeShelterRoute(network, startLocation);
                if (newRoute != null) {
                    shelterChanged = true;
                }
            }
        } else {
            newRoute = routePlanner.findNearestSafeShelterRoute(network, startLocation);
            if (newRoute != null && previousRoute != null
                    && !newRoute.getDestination().equals(previousRoute.getDestination())) {
                shelterChanged = true;
            }
        }

        if (newRoute == null) {
            this.activeRoute = null;
            if (hadPreviousRoute || previousWasUnsafe) {
                alerts.add("No safe route is currently available.");
            }
            return new ReplanResult(null, hadPreviousRoute, false, true, alerts);
        }

        boolean pathChanged = (previousRoute == null) || !previousRoute.usesSamePath(newRoute);
        this.activeRoute = newRoute;

        if (pathChanged) {
            if (shelterChanged) {
                alerts.add("Alternative evacuation route calculated to safer shelter: "
                        + newRoute.getDestination().getName());
            } else if (hadPreviousRoute) {
                alerts.add("Alternative evacuation route calculated (" + newRoute.getFormattedPathSummary() + ").");
            }
        }

        return new ReplanResult(newRoute, pathChanged, shelterChanged, false, alerts);
    }

    public void clearRoute() {
        this.activeRoute = null;
    }

    public Location getStartLocation() {
        return startLocation;
    }

    public void setStartLocation(Location startLocation) {
        this.startLocation = startLocation;
    }

    public Shelter getPreferredShelter() {
        return preferredShelter;
    }

    public void setPreferredShelter(Shelter preferredShelter) {
        this.preferredShelter = preferredShelter;
    }

    public EvacuationRoute getActiveRoute() {
        return activeRoute;
    }

    public RoutePlanner getRoutePlanner() {
        return routePlanner;
    }

    public RoadNetwork getNetwork() {
        return network;
    }
}
