package com.voltops.driver.models;

public class OperationalAlert {
    public String alertId;
    public String organizationId;
    public String driverId;
    public String vehicleId;
    public String assignmentId;
    public String chargingId;
    public String category;
    public String reason;
    public String message;
    public long createdAt;
    public String syncState;

    public OperationalAlert() {}
}
