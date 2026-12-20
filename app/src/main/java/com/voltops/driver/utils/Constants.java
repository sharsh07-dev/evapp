package com.voltops.driver.utils;

public final class Constants {
    private Constants() {}

    // Firestore Collections (VoltOps + ev_management compatible)
    public static final String COL_USERS = "users";
    public static final String COL_DRIVERS = "drivers";
    public static final String COL_VEHICLES = "vehicles";
    public static final String COL_ASSIGNMENTS = "assignments";
    public static final String COL_TRIPS = "trips";
    public static final String COL_DELIVERIES = "deliveries";
    public static final String COL_CHARGING_ASSIGNMENTS = "chargingAssignments";
    public static final String COL_NOTIFICATIONS = "notifications";
    public static final String COL_ALERTS = "operationalAlerts";

    // Realtime Database Paths
    public static final String RTDB_LIVE_LOCATIONS = "liveLocations";

    // Roles
    public static final String ROLE_DRIVER = "DRIVER";

    // Assignment Statuses
    public static final String ASSIGNMENT_NEW = "NEW";
    public static final String ASSIGNMENT_ACCEPTED = "ACCEPTED";
    public static final String ASSIGNMENT_IN_PROGRESS = "IN_PROGRESS";
    public static final String ASSIGNMENT_COMPLETED = "COMPLETED";
    public static final String ASSIGNMENT_REJECTED = "REJECTED";
    public static final String ASSIGNMENT_CANCELLED = "CANCELLED";

    // Delivery Statuses
    public static final String DELIVERY_PENDING = "PENDING";
    public static final String DELIVERY_ARRIVED = "ARRIVED";
    public static final String DELIVERY_DELIVERED = "DELIVERED";
    public static final String DELIVERY_FAILED = "FAILED";

    // Sync States
    public static final String SYNC_SYNCED = "SYNCED";
    public static final String SYNC_PENDING = "PENDING_SYNC";
    public static final String SYNC_FAILED = "SYNC_RETRY";

    // Charging Statuses
    public static final String CHARGING_ASSIGNED = "ASSIGNED";
    public static final String CHARGING_EN_ROUTE = "EN_ROUTE";
    public static final String CHARGING_CHARGING = "CHARGING";
    public static final String CHARGING_COMPLETED = "COMPLETED";
    public static final String CHARGING_UNAVAILABLE = "UNAVAILABLE_REPORTED";
    public static final String CHARGING_FAILED = "CHARGING_FAILED";

    // Notification Types
    public static final String NOTIF_ASSIGNMENT = "NEW_ASSIGNMENT";
    public static final String NOTIF_ROUTE_CHANGE = "ROUTE_CHANGE";
    public static final String NOTIF_REMINDER = "DELIVERY_REMINDER";
    public static final String NOTIF_TRAFFIC = "TRAFFIC_ALERT";
    public static final String NOTIF_BATTERY = "BATTERY_WARNING";
    public static final String NOTIF_CHARGING = "CHARGING_INSTRUCTION";
    public static final String NOTIF_DISPATCHER = "DISPATCHER_MESSAGE";
    public static final String NOTIF_EMERGENCY = "EMERGENCY_ALERT";

    // Intent Extras
    public static final String EXTRA_ASSIGNMENT_ID = "extra_assignment_id";
    public static final String EXTRA_DELIVERY_ID = "extra_delivery_id";
    public static final String EXTRA_CHARGING_ID = "extra_charging_id";

    // Foreground Service Actions
    public static final String ACTION_START_TRACKING = "com.voltops.driver.START_TRACKING";
    public static final String ACTION_STOP_TRACKING = "com.voltops.driver.STOP_TRACKING";
    public static final long DEFAULT_GPS_INTERVAL_MS = 5000L;
}
