package com.voltops.driver.models;

public class User {
    public String uid;
    public String driverId;         // ev_management: driver_id (e.g. DR0001)
    public String userId;           // ev_management: user_id (e.g. USR0001)
    public String name;
    public String email;
    public String phone;
    public String role;
    public String employeeId;
    public String organizationId;
    public String fleetManagerId;   // ev_management: fleet_manager_id (e.g. MGR001)
    public String depotId;
    public String depotName;
    public double depotLatitude;
    public double depotLongitude;
    public String shiftName;
    public boolean active;
    public boolean onDuty;
    public String assignedVehicleId;
    public double driverScore;      // ev_management: driver_score
    public String avatarInitials;

    public User() {}
}
