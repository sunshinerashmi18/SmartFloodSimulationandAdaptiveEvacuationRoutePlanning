package com.floodsim.model;

/**
 * Represents a hospital or emergency medical service center extending Location.
 */
public class Hospital extends Location implements EmergencyFacility {

    private int emergencyBeds;
    private String emergencyServices;

    public Hospital(
            String id,
            String name,
            double x,
            double y,
            double elevationMeters,
            int emergencyBeds,
            String emergencyServices,
            String regionNote) {
        super(id, name, x, y, elevationMeters, regionNote);
        setEmergencyBeds(emergencyBeds);
        this.emergencyServices = (emergencyServices == null || emergencyServices.isBlank())
                ? "Emergency Care, Ambulance"
                : emergencyServices.trim();
    }

    @Override
    public LocationType getLocationType() {
        return LocationType.HOSPITAL;
    }

    @Override
    public String getRoleDescription() {
        return String.format("Hospital (%d beds, Services: %s, Status: %s)",
                emergencyBeds, emergencyServices, getFacilityStatusSummary());
    }

    @Override
    public String getFacilityId() {
        return getId();
    }

    @Override
    public String getFacilityName() {
        return getName();
    }

    @Override
    public boolean isOperational() {
        return getFloodSeverity().ordinal() <= FloodSeverity.LOW_RISK.ordinal();
    }

    @Override
    public String getFacilityStatusSummary() {
        return isOperational()
                ? "Operational (" + emergencyBeds + " emergency beds)"
                : "Flood Impacted (" + getFloodSeverity().getLabel() + ")";
    }

    public int getEmergencyBeds() {
        return emergencyBeds;
    }

    public void setEmergencyBeds(int emergencyBeds) {
        if (emergencyBeds < 0) {
            throw new IllegalArgumentException("Emergency beds cannot be negative.");
        }
        this.emergencyBeds = emergencyBeds;
    }

    public String getEmergencyServices() {
        return emergencyServices;
    }

    public void setEmergencyServices(String emergencyServices) {
        this.emergencyServices = emergencyServices == null ? "" : emergencyServices.trim();
    }
}
