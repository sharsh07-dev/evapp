package com.voltops.driver.firebase;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.voltops.driver.models.AppNotification;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.ChargingAssignment;
import com.voltops.driver.models.Delivery;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.LiveLocation;
import com.voltops.driver.models.OperationalAlert;
import com.voltops.driver.models.User;
import com.voltops.driver.models.Vehicle;
import com.voltops.driver.utils.Constants;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FirestoreCollections {
    private FirestoreCollections() {}

    public static Map<String, Object> assignmentAcceptPayload(String status) {
        Map<String, Object> map = new HashMap<>();
        map.put("status", status);
        map.put("acceptedAt", FieldValue.serverTimestamp());
        return map;
    }

    public static Map<String, Object> assignmentStartPayload(String status) {
        Map<String, Object> map = new HashMap<>();
        map.put("status", status);
        map.put("startedAt", FieldValue.serverTimestamp());
        return map;
    }

    public static Map<String, Object> assignmentCompletePayload(String status) {
        Map<String, Object> map = new HashMap<>();
        map.put("status", status);
        map.put("completedAt", FieldValue.serverTimestamp());
        return map;
    }

    public static Map<String, Object> deliveryUpdatePayload(
            String status,
            String proofOfDeliveryUrl,
            double lat,
            double lng,
            String failureReason
    ) {
        Map<String, Object> map = new HashMap<>();
        map.put("status", status);
        map.put("deliveryTimestamp", FieldValue.serverTimestamp());
        map.put("deliveryLatitude", lat);
        map.put("deliveryLongitude", lng);
        if (proofOfDeliveryUrl != null && !proofOfDeliveryUrl.isEmpty()) {
            map.put("proofOfDeliveryUrl", proofOfDeliveryUrl);
        }
        if (failureReason != null && !failureReason.isEmpty()) {
            map.put("failureReason", failureReason);
        }
        return map;
    }

    /**
     * Emits both VoltOps fields and ev_management snake_case fields so web dashboards
     * from either schema stay synchronized in Firebase Realtime Database.
     */
    public static Map<String, Object> liveLocationPayload(LiveLocation loc, String driverCode) {
        Map<String, Object> map = new HashMap<>();
        map.put("latitude", loc.latitude);
        map.put("longitude", loc.longitude);
        map.put("speed", loc.speed);
        map.put("speed_kmph", Math.round(loc.speed * 3.6 * 10.0) / 10.0);
        map.put("heading", loc.heading);
        map.put("batterySOC", loc.batterySOC);
        map.put("battery_percentage", loc.batterySOC);
        map.put("timestamp", loc.timestamp);
        map.put("assignmentId", loc.assignmentId);
        map.put("vehicleId", loc.vehicleId);
        map.put("vehicle_id", loc.vehicleId);
        if (driverCode != null && !driverCode.isEmpty()) {
            map.put("driver_id", driverCode);
        }
        return map;
    }

    public static Map<String, Object> liveLocationPayload(LiveLocation loc) {
        return liveLocationPayload(loc, loc.driverId);
    }

    public static Map<String, Object> alertPayload(OperationalAlert alert) {
        Map<String, Object> map = new HashMap<>();
        map.put("alertId", alert.alertId);
        map.put("organizationId", alert.organizationId);
        map.put("fleet_manager_id", alert.organizationId);
        map.put("driverId", alert.driverId);
        map.put("vehicleId", alert.vehicleId);
        map.put("vehicle_id", alert.vehicleId);
        map.put("assignmentId", alert.assignmentId);
        map.put("chargingId", alert.chargingId);
        map.put("category", alert.category);
        map.put("reason", alert.reason);
        map.put("message", alert.message);
        map.put("createdAt", FieldValue.serverTimestamp());
        return map;
    }

    // Defensive dual-schema mappers (VoltOps camelCase + ev_management snake_case)

    public static User toUser(DocumentSnapshot doc) {
        User u = new User();
        u.uid = doc.getId();
        u.driverId = firstStr(doc, "driver_id", "driverId", u.uid);
        u.userId = firstStr(doc, "user_id", "userId", u.uid);
        u.name = firstStr(doc, "name", "driver_name", "VoltOps Driver");
        u.email = firstStr(doc, "email", "driver_email", "");
        u.phone = firstStr(doc, "phone", "driver_phone", "");
        String rawRole = firstStr(doc, "role", "user_role", "DRIVER");
        u.role = "driver".equalsIgnoreCase(rawRole) ? Constants.ROLE_DRIVER : rawRole.toUpperCase(Locale.ROOT);
        u.employeeId = firstStr(doc, "employeeId", "driver_id", u.uid);
        u.fleetManagerId = firstStr(doc, "fleet_manager_id", "fleetManagerId", "");
        u.organizationId = firstStr(doc, "organizationId", "fleet_manager_id", u.fleetManagerId);
        u.depotId = firstStr(doc, "depotId", "depot_id", u.fleetManagerId);
        u.depotName = firstStr(doc, "depotName", "assigned_city", "Assigned Hub");
        u.depotLatitude = firstDbl(doc, "depotLatitude", "start_latitude", 12.9716);
        u.depotLongitude = firstDbl(doc, "depotLongitude", "start_longitude", 77.5946);
        u.shiftName = firstStr(doc, "shiftName", "shift_name", "Active Fleet Shift");

        Object activeObj = doc.get("active");
        if (activeObj instanceof Boolean) {
            u.active = (Boolean) activeObj;
        } else {
            String accStatus = firstStr(doc, "account_status", "status", "Active");
            u.active = !"Inactive".equalsIgnoreCase(accStatus) && !"Suspended".equalsIgnoreCase(accStatus);
        }
        u.onDuty = bool(doc.get("onDuty"), bool(doc.get("on_duty"), true));
        u.assignedVehicleId = firstStr(doc, "assignedVehicleId", "vehicle_id", "");
        u.driverScore = firstDbl(doc, "driverScore", "driver_score", 85.0);
        u.avatarInitials = buildInitials(u.name);
        return u;
    }

    public static Vehicle toVehicle(DocumentSnapshot doc) {
        Vehicle v = new Vehicle();
        v.vehicleId = firstStr(doc, "vehicleId", "vehicle_id", doc.getId());
        v.vin = firstStr(doc, "vin", "VIN", "");
        v.registrationNumber = firstStr(doc, "registrationNumber", "registration_number", v.vehicleId);
        v.make = firstStr(doc, "vehicle_make", "make", "");
        String rawModel = firstStr(doc, "model", "vehicle_model", "Electric Fleet Vehicle");
        v.model = (!v.make.isEmpty() && !rawModel.startsWith(v.make)) ? (v.make + " " + rawModel) : rawModel;
        v.carType = firstStr(doc, "car_type", "carType", "EV");
        v.batteryCapacityKwh = firstDbl(doc, "batteryCapacityKwh", "battery_capacity_kwh", 26.0);
        v.currentSOC = firstInt(doc, "currentSOC", "battery_percentage", 72);
        v.estimatedRangeKm = firstDbl(doc, "estimatedRangeKm", "remaining_range_km", v.currentSOC * 1.18);
        v.batteryHealthPercent = firstInt(doc, "batteryHealthPercent", "battery_health_percent", 96);
        v.batteryTemperature = firstDbl(doc, "batteryTemperature", "battery_temperature", 28.0);
        v.batteryVoltage = firstDbl(doc, "batteryVoltage", "battery_voltage", 385.0);
        v.chargingCycles = firstInt(doc, "chargingCycles", "charging_cycles", 180);
        v.motorTemperature = firstDbl(doc, "motorTemperature", "motor_temperature", 62.0);
        v.motorEfficiency = firstDbl(doc, "motorEfficiency", "motor_efficiency", 94.0);
        v.tireHealthPercent = firstInt(doc, "tireHealthPercent", "tire_health_percent", 88);
        v.maintenanceAlert = firstStr(doc, "maintenanceAlert", "maintenance_alert", "None");
        v.status = firstStr(doc, "status", "vehicle_status", "Active");
        v.chargingStatus = firstStr(doc, "chargingStatus", "charging_status", "Not Charging");
        v.latitude = firstDbl(doc, "latitude", "lat", 0.0);
        v.longitude = firstDbl(doc, "longitude", "lng", 0.0);
        v.assignedDriverId = firstStr(doc, "assignedDriverId", "driver_id", "");
        v.organizationId = firstStr(doc, "organizationId", "fleet_manager_id", "");
        v.depotId = firstStr(doc, "depotId", "depot_id", "");
        v.isSimulatedTelemetry = false;
        return v;
    }

    @SuppressWarnings("unchecked")
    public static Assignment toAssignment(DocumentSnapshot doc) {
        Assignment a = new Assignment();
        a.assignmentId = firstStr(doc, "assignmentId", "trip_id", doc.getId());
        a.driverId = firstStr(doc, "driverId", "driver_id", "");
        a.driverCode = firstStr(doc, "driver_id", "driverCode", a.driverId);
        a.vehicleId = firstStr(doc, "vehicleId", "vehicle_id", "");
        a.vehicleRegistration = firstStr(doc, "vehicleRegistration", "registration_number", a.vehicleId);
        a.fleetManagerId = firstStr(doc, "fleet_manager_id", "fleetManagerId", "");
        a.organizationId = firstStr(doc, "organizationId", "fleet_manager_id", a.fleetManagerId);
        a.depotId = firstStr(doc, "depotId", "depot_id", a.fleetManagerId);
        a.depotName = firstStr(doc, "depotName", "start_location", "VoltOps Hub");
        a.depotLatitude = firstDbl(doc, "depotLatitude", "start_latitude", 12.9716);
        a.depotLongitude = firstDbl(doc, "depotLongitude", "start_longitude", 77.5946);
        a.pickupLocation = firstStr(doc, "pickupLocation", "start_location", a.depotName);

        Object orderIdsObj = doc.get("orderIds");
        if (orderIdsObj instanceof List<?>) {
            for (Object o : (List<?>) orderIdsObj) {
                if (o != null) a.orderIds.add(o.toString());
            }
        }

        Object stopsObj = doc.get("orderedStops");
        if (stopsObj instanceof List<?>) {
            int idx = 1;
            for (Object item : (List<?>) stopsObj) {
                if (item instanceof Map<?, ?>) {
                    Map<String, Object> m = (Map<String, Object>) item;
                    DeliveryStop s = new DeliveryStop();
                    s.stopOrder = integer(m.get("stopOrder"), idx);
                    s.orderId = str(m.get("orderId"), "ORD-" + idx);
                    s.deliveryId = str(m.get("deliveryId"), s.orderId);
                    s.customerName = str(m.get("customerName"), "Customer " + idx);
                    s.address = str(m.get("address"), str(m.get("deliveryAddress"), ""));
                    s.latitude = dbl(m.get("latitude"), a.depotLatitude);
                    s.longitude = dbl(m.get("longitude"), a.depotLongitude);
                    s.etaText = str(m.get("etaText"), "--");
                    s.status = str(m.get("status"), Constants.DELIVERY_PENDING);
                    a.orderedStops.add(s);
                    idx++;
                }
            }
        }

        // Compatibility: if record comes from ev_management TripRecord without orderedStops
        String dest = firstStr(doc, "destination", "deliveryAddress", "");
        if (a.orderedStops.isEmpty() && !dest.isEmpty()) {
            DeliveryStop tripStop = new DeliveryStop();
            tripStop.stopOrder = 1;
            tripStop.orderId = a.assignmentId;
            tripStop.deliveryId = "DEL-" + a.assignmentId;
            tripStop.customerName = dest;
            tripStop.address = dest;
            tripStop.latitude = firstDbl(doc, "destination_latitude", "latitude", a.depotLatitude);
            tripStop.longitude = firstDbl(doc, "destination_longitude", "longitude", a.depotLongitude);
            int etaMin = firstInt(doc, "eta_minutes", "trip_duration_min", 30);
            tripStop.etaText = etaMin + " min";
            tripStop.status = Constants.DELIVERY_PENDING;
            a.orderedStops.add(tripStop);
            if (a.orderIds.isEmpty()) a.orderIds.add(tripStop.orderId);
        }

        a.totalDistanceKm = firstDbl(doc, "totalDistanceKm", "route_distance_km",
                firstDbl(doc, "distance_travelled_km", "totalDistanceKm", 0.0));
        a.estimatedDurationMinutes = firstInt(doc, "estimatedDurationMinutes", "eta_minutes",
                firstInt(doc, "trip_duration_min", "estimatedDurationMinutes", 0));
        a.startingSOC = firstInt(doc, "startingSOC", "battery_percentage", 75);
        a.predictedArrivalSOC = firstInt(doc, "predictedArrivalSOC", "predicted_arrival_soc",
                Math.max(10, a.startingSOC - (int) Math.round(a.totalDistanceKm * 0.45)));
        a.routePolyline = firstStr(doc, "routePolyline", "route_polyline", "");
        a.roadType = firstStr(doc, "road_type", "roadType", "Mixed");
        a.trafficLevel = firstStr(doc, "traffic_level", "trafficLevel", "Moderate");
        a.weatherCondition = firstStr(doc, "weather_condition", "weatherCondition", "Clear");
        a.status = firstStr(doc, "status", "trip_status", Constants.ASSIGNMENT_NEW);
        a.routeRevised = bool(doc.get("routeRevised"), false);
        a.publishedAt = firstMillis(doc, "publishedAt", "timestamp");
        a.acceptedAt = millis(doc.get("acceptedAt"));
        a.startedAt = millis(doc.get("startedAt"));
        a.completedAt = millis(doc.get("completedAt"));
        a.syncState = Constants.SYNC_SYNCED;
        return a;
    }

    public static Delivery toDelivery(DocumentSnapshot doc) {
        Delivery d = new Delivery();
        d.deliveryId = doc.getId();
        d.orderId = firstStr(doc, "orderId", "order_id", doc.getId());
        d.assignmentId = firstStr(doc, "assignmentId", "trip_id", "");
        d.driverId = firstStr(doc, "driverId", "driver_id", "");
        d.organizationId = firstStr(doc, "organizationId", "fleet_manager_id", "");
        d.customerName = firstStr(doc, "customerName", "destination", "Customer");
        d.customerPhone = firstStr(doc, "customerPhone", "customer_phone", "");
        d.phoneAuthorized = bool(doc.get("phoneAuthorized"), !d.customerPhone.isEmpty());
        d.deliveryAddress = firstStr(doc, "deliveryAddress", "destination", "");
        d.deliveryInstructions = firstStr(doc, "deliveryInstructions", "instructions", "Standard delivery");
        d.packageInfo = firstStr(doc, "packageInfo", "package_info", "Standard parcel");
        d.etaText = firstStr(doc, "etaText", "eta", "--");
        d.latitude = firstDbl(doc, "latitude", "destination_latitude", 0.0);
        d.longitude = firstDbl(doc, "longitude", "destination_longitude", 0.0);
        d.otpRequired = bool(doc.get("otpRequired"), false);
        d.expectedOtp = str(doc.get("expectedOtp"), "");
        d.podPhotoRequired = bool(doc.get("podPhotoRequired"), false);
        d.status = str(doc.get("status"), Constants.DELIVERY_PENDING);
        d.proofOfDeliveryUrl = str(doc.get("proofOfDeliveryUrl"), "");
        d.deliveryTimestamp = millis(doc.get("deliveryTimestamp"));
        d.deliveryLatitude = dbl(doc.get("deliveryLatitude"), 0.0);
        d.deliveryLongitude = dbl(doc.get("deliveryLongitude"), 0.0);
        d.failureReason = str(doc.get("failureReason"), "");
        d.syncState = Constants.SYNC_SYNCED;
        return d;
    }

    public static ChargingAssignment toCharging(DocumentSnapshot doc) {
        ChargingAssignment c = new ChargingAssignment();
        c.chargingId = doc.getId();
        c.driverId = firstStr(doc, "driverId", "driver_id", "");
        c.vehicleId = firstStr(doc, "vehicleId", "vehicle_id", "");
        c.stationId = firstStr(doc, "stationId", "charging_station_id", "");
        c.stationName = firstStr(doc, "stationName", "station_name",
                c.stationId.isEmpty() ? "VoltOps Charging Station" : "Charging Hub " + c.stationId);
        c.stationAddress = firstStr(doc, "stationAddress", "address", "");
        c.chargerId = firstStr(doc, "chargerId", "charging_station_id", c.stationId);
        c.chargerType = firstStr(doc, "charger_type", "chargerType", "DC Fast Charger");
        c.chargerAvailability = firstStr(doc, "chargerAvailability", "charger_availability", "AVAILABLE");
        c.latitude = dbl(doc.get("latitude"), 0.0);
        c.longitude = dbl(doc.get("longitude"), 0.0);
        c.targetSOC = firstInt(doc, "targetSOC", "target_soc", 85);
        c.scheduledStartTime = firstStr(doc, "scheduledStartTime", "scheduled_start_time", "--");
        c.scheduledEndTime = firstStr(doc, "scheduledEndTime", "scheduled_end_time", "--");
        c.estimatedDurationMinutes = firstInt(doc, "estimatedDurationMinutes", "charging_duration_min", 30);
        c.chargingCostRs = firstDbl(doc, "chargingCostRs", "charging_cost_rs", 0.0);
        c.status = firstStr(doc, "status", "charging_status", Constants.CHARGING_ASSIGNED);
        c.syncState = Constants.SYNC_SYNCED;
        return c;
    }

    public static AppNotification toNotification(DocumentSnapshot doc) {
        AppNotification n = new AppNotification();
        n.notificationId = doc.getId();
        n.recipientId = firstStr(doc, "recipientId", "driver_id", "");
        n.title = str(doc.get("title"), "VoltOps Update");
        n.body = str(doc.get("body"), "");
        n.type = str(doc.get("type"), Constants.NOTIF_DISPATCHER);
        n.assignmentId = firstStr(doc, "assignmentId", "trip_id", "");
        n.deliveryId = str(doc.get("deliveryId"), "");
        n.chargingId = str(doc.get("chargingId"), "");
        n.createdAt = firstMillis(doc, "createdAt", "timestamp");
        n.read = bool(doc.get("read"), false);
        return n;
    }

    private static String buildInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "DR";
        String[] parts = name.trim().split("[\\s_]+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    private static String firstStr(DocumentSnapshot doc, String k1, String k2, String def) {
        Object v = doc.get(k1);
        if (v != null && !v.toString().isEmpty()) return v.toString();
        Object v2 = doc.get(k2);
        return (v2 != null && !v2.toString().isEmpty()) ? v2.toString() : def;
    }

    private static int firstInt(DocumentSnapshot doc, String k1, String k2, int def) {
        Object v = doc.get(k1);
        if (v instanceof Number) return ((Number) v).intValue();
        Object v2 = doc.get(k2);
        return v2 instanceof Number ? ((Number) v2).intValue() : def;
    }

    private static double firstDbl(DocumentSnapshot doc, String k1, String k2, double def) {
        Object v = doc.get(k1);
        if (v instanceof Number) return ((Number) v).doubleValue();
        Object v2 = doc.get(k2);
        return v2 instanceof Number ? ((Number) v2).doubleValue() : def;
    }

    private static long firstMillis(DocumentSnapshot doc, String k1, String k2) {
        long m = millis(doc.get(k1));
        return m > 0 ? m : millis(doc.get(k2));
    }

    private static String str(Object obj, String def) {
        return obj != null ? obj.toString() : def;
    }

    private static boolean bool(Object obj, boolean def) {
        return obj instanceof Boolean ? (Boolean) obj : def;
    }

    private static int integer(Object obj, int def) {
        return obj instanceof Number ? ((Number) obj).intValue() : def;
    }

    private static double dbl(Object obj, double def) {
        return obj instanceof Number ? ((Number) obj).doubleValue() : def;
    }

    private static long millis(Object obj) {
        if (obj instanceof Timestamp) {
            return ((Timestamp) obj).toDate().getTime();
        }
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        if (obj instanceof String) {
            String s = ((String) obj).trim();
            if (s.isEmpty()) return 0L;
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException ignored) {}
            try {
                Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(s);
                if (d != null) return d.getTime();
            } catch (Exception ignored) {}
        }
        return 0L;
    }
}
