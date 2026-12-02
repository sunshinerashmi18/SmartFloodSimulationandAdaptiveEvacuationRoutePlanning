package com.floodsim.model;

/**
 * Interface for critical emergency facilities such as evacuation shelters and hospitals.
 */
public interface EmergencyFacility {

    String getFacilityId();

    String getFacilityName();

    boolean isOperational();

    String getFacilityStatusSummary();
}
