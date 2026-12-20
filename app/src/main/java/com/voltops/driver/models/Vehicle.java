package com.voltops.driver.models;

public class Vehicle {
    public String vehicleId;
    public String vin;
    public String registrationNumber;
    public String make;
    public String model;
    public String carType;
    public double batteryCapacityKwh;
    public int currentSOC;
    public double estimatedRangeKm;
    public int batteryHealthPercent;
    public double batteryTemperature;
    public double batteryVoltage;
    public int chargingCycles;
    public double motorTemperature;
    public double motorEfficiency;
    public int tireHealthPercent;
    public String maintenanceAlert;
    public String status;
    public String chargingStatus;
    public double latitude;
    public double longitude;
    public String assignedDriverId;
    public String organizationId;
    public String depotId;
    public boolean isSimulatedTelemetry;

    public Vehicle() {}
}
