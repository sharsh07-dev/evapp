package com.voltops.driver.models;

public class ChargingAssignment {
    public String chargingId;
    public String driverId;
    public String vehicleId;
    public String stationId;
    public String stationName;
    public String stationAddress;
    public String chargerId;
    public String chargerType;
    public String chargerAvailability;
    public double latitude;
    public double longitude;
    public int targetSOC;
    public String scheduledStartTime;
    public String scheduledEndTime;
    public int estimatedDurationMinutes;
    public double chargingCostRs;
    public String status;
    public String syncState;

    public ChargingAssignment() {}
}
