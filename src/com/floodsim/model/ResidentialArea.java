package com.floodsim.model;

/**
 * Represents a residential settlement or flood-vulnerable village cluster in the simulation.
 */
public class ResidentialArea extends Location {

    private int estimatedPopulation;
    private String vulnerabilityNote;

    public ResidentialArea(
            String id,
            String name,
            double x,
            double y,
            double elevationMeters,
            int estimatedPopulation,
            String regionNote) {
        super(id, name, x, y, elevationMeters, regionNote);
        setEstimatedPopulation(estimatedPopulation);
        this.vulnerabilityNote = isLowLying()
                ? "Low-lying flood-prone settlement"
                : "Elevated residential zone";
    }

    @Override
    public LocationType getLocationType() {
        return LocationType.RESIDENTIAL;
    }

    @Override
    public String getRoleDescription() {
        return String.format("Residential zone (Pop. ~%d, Elev. %.1fm) - %s",
                estimatedPopulation, getElevationMeters(), vulnerabilityNote);
    }

    public boolean isEvacuationRecommended() {
        return getFloodSeverity().ordinal() >= FloodSeverity.MODERATE_RISK.ordinal();
    }

    public int getEstimatedPopulation() {
        return estimatedPopulation;
    }

    public void setEstimatedPopulation(int estimatedPopulation) {
        if (estimatedPopulation < 0) {
            throw new IllegalArgumentException("Estimated population cannot be negative.");
        }
        this.estimatedPopulation = estimatedPopulation;
    }

    public String getVulnerabilityNote() {
        return vulnerabilityNote;
    }

    public void setVulnerabilityNote(String vulnerabilityNote) {
        this.vulnerabilityNote = vulnerabilityNote == null ? "" : vulnerabilityNote.trim();
    }
}
