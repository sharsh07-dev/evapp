package com.voltops.driver.models;

public class LiveLocation {
    public String driverId;
    public String assignmentId;
    public String vehicleId;
    public double latitude;
    public double longitude;
    public float speed;
    public float heading;
    public int batterySOC;
    public long timestamp;
    public String syncState;

    public LiveLocation() {}
}
