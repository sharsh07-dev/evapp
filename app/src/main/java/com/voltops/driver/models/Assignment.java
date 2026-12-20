package com.voltops.driver.models;

import java.util.ArrayList;
import java.util.List;

public class Assignment {
    public String assignmentId;
    public String driverId;
    public String driverCode;       // ev_management: driver_id (e.g. DR0001)
    public String vehicleId;
    public String vehicleRegistration;
    public String organizationId;
    public String fleetManagerId;   // ev_management: fleet_manager_id (e.g. MGR001)
    public String depotId;
    public String depotName;
    public double depotLatitude;
    public double depotLongitude;
    public String pickupLocation;
    public List<String> orderIds = new ArrayList<>();
    public List<DeliveryStop> orderedStops = new ArrayList<>();
    public double totalDistanceKm;
    public int estimatedDurationMinutes;
    public int startingSOC;
    public int predictedArrivalSOC;
    public String routePolyline;
    public String roadType;
    public String trafficLevel;
    public String weatherCondition;
    public String status;
    public boolean routeRevised;
    public long publishedAt;
    public long acceptedAt;
    public long startedAt;
    public long completedAt;
    public String syncState;

    public Assignment() {}
}
