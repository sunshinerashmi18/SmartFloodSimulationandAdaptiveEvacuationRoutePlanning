package com.floodsim.model;

/**
 * Represents an evacuation shelter extending Location and implementing EmergencyFacility.
 * Tracks shelter capacity, current occupancy, and flood safety status.
 */
public class Shelter extends Location implements EmergencyFacility {

    private int capacity;
    private int currentOccupancy;
    private boolean manuallyClosed;

    public Shelter(
            String id,
            String name,
            double x,
            double y,
            double elevationMeters,
            int capacity,
            int currentOccupancy,
            String regionNote) {
        super(id, name, x, y, elevationMeters, regionNote);
        setCapacity(capacity);
        setCurrentOccupancy(currentOccupancy);
        this.manuallyClosed = false;
    }

    @Override
    public LocationType getLocationType() {
        return LocationType.SHELTER;
    }

    @Override
    public String getRoleDescription() {
        return String.format("Shelter (%d/%d occupied, %d free, %s)",
                currentOccupancy, capacity, getAvailableSpace(), getSafetyStatusLabel());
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
        return isAvailable();
    }

    @Override
    public String getFacilityStatusSummary() {
        if (manuallyClosed) {
            return "Closed";
        }
        if (isFlooded()) {
            return "Flooded (" + getFloodSeverity().getLabel() + ")";
        }
        if (isFull()) {
            return "Full (0 space)";
        }
        return "Available (" + getAvailableSpace() + " spaces)";
    }

    public String getSafetyStatusLabel() {
        if (manuallyClosed) {
            return "Closed";
        }
        if (isFlooded()) {
            return "Flooded - Unsafe";
        }
        if (isFull()) {
            return "Full";
        }
        return "Safe & Available";
    }

    public boolean isAvailable() {
        return !manuallyClosed && !isFlooded() && !isFull();
    }

    public boolean isFull() {
        return currentOccupancy >= capacity;
    }

    public int getAvailableSpace() {
        return Math.max(0, capacity - currentOccupancy);
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Shelter capacity must be positive.");
        }
        this.capacity = capacity;
        if (this.currentOccupancy > this.capacity) {
            this.currentOccupancy = this.capacity;
        }
    }

    public int getCurrentOccupancy() {
        return currentOccupancy;
    }

    public void setCurrentOccupancy(int currentOccupancy) {
        if (currentOccupancy < 0 || currentOccupancy > capacity) {
            throw new IllegalArgumentException(
                    "Occupancy must be between 0 and capacity (" + capacity + "): " + currentOccupancy);
        }
        this.currentOccupancy = currentOccupancy;
    }

    public boolean isManuallyClosed() {
        return manuallyClosed;
    }

    public void setManuallyClosed(boolean manuallyClosed) {
        this.manuallyClosed = manuallyClosed;
    }
}
