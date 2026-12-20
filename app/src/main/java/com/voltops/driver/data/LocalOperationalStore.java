package com.voltops.driver.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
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

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LocalOperationalStore {
    private static final String PREF_STORE = "voltops_local_operational_store";
    private static final String KEY_STATE = "store_state_json_v2";

    public static class StoreState {
        public User driver;
        public Vehicle vehicle;
        public List<Assignment> assignments = new ArrayList<>();
        public Map<String, Delivery> deliveries = new HashMap<>();
        public ChargingAssignment chargingAssignment;
        public List<AppNotification> notifications = new ArrayList<>();
        public List<OperationalAlert> alerts = new ArrayList<>();
        public LiveLocation latestLocation;
    }

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();
    private StoreState state;

    public LocalOperationalStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_STORE, Context.MODE_PRIVATE);
        loadOrSeed();
    }

    private synchronized void loadOrSeed() {
        String raw = prefs.getString(KEY_STATE, null);
        if (raw != null) {
            Type type = new TypeToken<StoreState>() {}.getType();
            StoreState parsed = gson.fromJson(raw, type);
            if (parsed != null && parsed.driver != null && parsed.vehicle != null) {
                this.state = parsed;
                return;
            }
        }
        resetToSeed();
    }

    public synchronized void resetToSeed() {
        long now = System.currentTimeMillis();
        StoreState s = new StoreState();

        // Seed aligned with ev_management Driver_Master_240 (DR0001 / USR0001 / MGR001 / VH00001)
        User driver = new User();
        driver.uid = "DR0001";
        driver.driverId = "DR0001";
        driver.userId = "USR0001";
        driver.name = "Driver_001";
        driver.email = "driver001@fleetev.in";
        driver.phone = "+917667779376";
        driver.role = Constants.ROLE_DRIVER;
        driver.employeeId = "DR0001";
        driver.fleetManagerId = "MGR001";
        driver.organizationId = "MGR001";
        driver.depotId = "MGR001";
        driver.depotName = "Delhi Central EV Hub";
        driver.depotLatitude = 28.6139;
        driver.depotLongitude = 77.2090;
        driver.shiftName = "Morning Shift • 08:00 – 16:00";
        driver.active = true;
        driver.onDuty = true;
        driver.assignedVehicleId = "VH00001";
        driver.driverScore = 78.4;
        driver.avatarInitials = "D1";
        s.driver = driver;

        Vehicle vehicle = new Vehicle();
        vehicle.vehicleId = "VH00001";
        vehicle.vin = "IN66722344";
        vehicle.registrationNumber = "MH53EV5552";
        vehicle.make = "Tata";
        vehicle.model = "Tata Tigor EV";
        vehicle.carType = "Sedan";
        vehicle.batteryCapacityKwh = 26.0;
        vehicle.currentSOC = 69;
        vehicle.estimatedRangeKm = 116.8;
        vehicle.batteryHealthPercent = 98;
        vehicle.batteryTemperature = 28.1;
        vehicle.batteryVoltage = 398.5;
        vehicle.chargingCycles = 1175;
        vehicle.motorTemperature = 77.5;
        vehicle.motorEfficiency = 96.8;
        vehicle.tireHealthPercent = 82;
        vehicle.maintenanceAlert = "Brake Inspection";
        vehicle.status = "Active";
        vehicle.chargingStatus = "Not Charging";
        vehicle.latitude = 28.6139;
        vehicle.longitude = 77.2090;
        vehicle.assignedDriverId = driver.driverId;
        vehicle.organizationId = driver.organizationId;
        vehicle.depotId = driver.depotId;
        vehicle.isSimulatedTelemetry = true;
        s.vehicle = vehicle;

        Assignment primary = new Assignment();
        primary.assignmentId = "ASN-DR0001-01";
        primary.driverId = driver.uid;
        primary.driverCode = driver.driverId;
        primary.vehicleId = vehicle.vehicleId;
        primary.vehicleRegistration = vehicle.registrationNumber;
        primary.fleetManagerId = driver.fleetManagerId;
        primary.organizationId = driver.organizationId;
        primary.depotId = driver.depotId;
        primary.depotName = driver.depotName;
        primary.depotLatitude = 28.6139;
        primary.depotLongitude = 77.2090;
        primary.pickupLocation = "Delhi Central EV Hub – Bay 4";
        primary.orderIds = Arrays.asList("ORD-901", "ORD-902", "ORD-903", "ORD-904");
        primary.totalDistanceKm = 18.0;
        primary.estimatedDurationMinutes = 52;
        primary.startingSOC = 69;
        primary.predictedArrivalSOC = 51;
        primary.roadType = "Mixed";
        primary.trafficLevel = "Low";
        primary.weatherCondition = "Clear";
        primary.status = Constants.ASSIGNMENT_NEW;
        primary.publishedAt = now - 12 * 60_000L;
        primary.syncState = Constants.SYNC_SYNCED;

        DeliveryStop st1 = makeStop(1, "ORD-901", "DEL-901", "Ananya Sharma",
                "Connaught Place Block B, New Delhi", 28.6315, 77.2167, "10:15 AM", Constants.DELIVERY_PENDING);
        DeliveryStop st2 = makeStop(2, "ORD-902", "DEL-902", "GreenBasket Organics",
                "Khan Market Lane 2, New Delhi", 28.6001, 77.2270, "10:35 AM", Constants.DELIVERY_PENDING);
        DeliveryStop st3 = makeStop(3, "ORD-903", "DEL-903", "Rohan Deshmukh",
                "Lajpat Nagar II, New Delhi", 28.5677, 77.2433, "10:55 AM", Constants.DELIVERY_PENDING);
        DeliveryStop st4 = makeStop(4, "ORD-904", "DEL-904", "MedPlus Hub #18",
                "Nehru Place Commercial Complex", 28.5494, 77.2519, "11:15 AM", Constants.DELIVERY_PENDING);
        primary.orderedStops = new ArrayList<>(Arrays.asList(st1, st2, st3, st4));

        s.deliveries.put("DEL-901", makeDelivery(st1, primary.assignmentId, driver, "+91 99001 11223", true,
                "Ring intercom #204; fragile cold-chain box.", "2x Fresh Produce Crates (6.4 kg)", true, "4821", true, Constants.DELIVERY_PENDING));
        s.deliveries.put("DEL-902", makeDelivery(st2, primary.assignmentId, driver, "+91 99002 22334", true,
                "Deliver at rear loading dock.", "4x Eco Pantry Cartons (18.0 kg)", false, "", true, Constants.DELIVERY_PENDING));
        s.deliveries.put("DEL-903", makeDelivery(st3, primary.assignmentId, driver, "+91 99003 33445", false,
                "Leave with security only if OTP verified.", "1x Medical Electronics Parcel (2.1 kg)", true, "7390", true, Constants.DELIVERY_PENDING));
        s.deliveries.put("DEL-904", makeDelivery(st4, primary.assignmentId, driver, "+91 99004 44556", true,
                "Ask for store supervisor Priya at counter.", "3x Pharmacy Cold Packs (9.5 kg)", false, "", true, Constants.DELIVERY_PENDING));

        Assignment upcoming = new Assignment();
        upcoming.assignmentId = "ASN-DR0001-02";
        upcoming.driverId = driver.uid;
        upcoming.driverCode = driver.driverId;
        upcoming.vehicleId = vehicle.vehicleId;
        upcoming.vehicleRegistration = vehicle.registrationNumber;
        upcoming.fleetManagerId = driver.fleetManagerId;
        upcoming.organizationId = driver.organizationId;
        upcoming.depotId = driver.depotId;
        upcoming.depotName = driver.depotName;
        upcoming.depotLatitude = 28.6139;
        upcoming.depotLongitude = 77.2090;
        upcoming.pickupLocation = "South Delhi Micro-Fulfillment Dock";
        upcoming.orderIds = Arrays.asList("ORD-911", "ORD-912");
        upcoming.totalDistanceKm = 11.4;
        upcoming.estimatedDurationMinutes = 34;
        upcoming.startingSOC = 85;
        upcoming.predictedArrivalSOC = 74;
        upcoming.status = Constants.ASSIGNMENT_ACCEPTED;
        upcoming.publishedAt = now - 30 * 60_000L;
        upcoming.acceptedAt = now - 25 * 60_000L;
        upcoming.syncState = Constants.SYNC_SYNCED;

        DeliveryStop up1 = makeStop(1, "ORD-911", "DEL-911", "Kiran Rao",
                "Greater Kailash I, M-Block", 28.5491, 77.2345, "02:10 PM", Constants.DELIVERY_PENDING);
        DeliveryStop up2 = makeStop(2, "ORD-912", "DEL-912", "UrbanBrew Cafe",
                "Hauz Khas Village Gate", 28.5535, 77.1944, "02:35 PM", Constants.DELIVERY_PENDING);
        upcoming.orderedStops = new ArrayList<>(Arrays.asList(up1, up2));
        s.deliveries.put("DEL-911", makeDelivery(up1, upcoming.assignmentId, driver, "+91 98450 55110", true,
                "Call upon arrival at main gate.", "3x Roastery Boxes (7.2 kg)", false, "", true, Constants.DELIVERY_PENDING));
        s.deliveries.put("DEL-912", makeDelivery(up2, upcoming.assignmentId, driver, "+91 98450 66220", true,
                "Side entrance delivery.", "2x Dairy Coolers (11.0 kg)", false, "", true, Constants.DELIVERY_PENDING));

        Assignment completed = new Assignment();
        completed.assignmentId = "ASN-DR0001-00";
        completed.driverId = driver.uid;
        completed.driverCode = driver.driverId;
        completed.vehicleId = vehicle.vehicleId;
        completed.vehicleRegistration = vehicle.registrationNumber;
        completed.fleetManagerId = driver.fleetManagerId;
        completed.organizationId = driver.organizationId;
        completed.depotId = driver.depotId;
        completed.depotName = driver.depotName;
        completed.depotLatitude = 28.6139;
        completed.depotLongitude = 77.2090;
        completed.pickupLocation = "Delhi Central EV Hub – Bay 2";
        completed.orderIds = Arrays.asList("ORD-881", "ORD-882", "ORD-883");
        completed.totalDistanceKm = 14.2;
        completed.estimatedDurationMinutes = 38;
        completed.startingSOC = 88;
        completed.predictedArrivalSOC = 74;
        completed.status = Constants.ASSIGNMENT_COMPLETED;
        completed.publishedAt = now - 180 * 60_000L;
        completed.acceptedAt = now - 175 * 60_000L;
        completed.startedAt = now - 170 * 60_000L;
        completed.completedAt = now - 125 * 60_000L;
        completed.syncState = Constants.SYNC_SYNCED;

        DeliveryStop c1 = makeStop(1, "ORD-881", "DEL-881", "Vikram Nair", "Janpath Plaza", 28.6258, 77.2194, "08:30 AM", Constants.DELIVERY_DELIVERED);
        DeliveryStop c2 = makeStop(2, "ORD-882", "DEL-882", "FreshMart Express", "Mandi House Circle", 28.6256, 77.2342, "08:50 AM", Constants.DELIVERY_DELIVERED);
        DeliveryStop c3 = makeStop(3, "ORD-883", "DEL-883", "Neha Kulkarni", "India Gate East", 28.6129, 77.2295, "09:10 AM", Constants.DELIVERY_DELIVERED);
        completed.orderedStops = new ArrayList<>(Arrays.asList(c1, c2, c3));
        s.deliveries.put("DEL-881", makeDelivery(c1, completed.assignmentId, driver, "+91 98111 00001", false, "Delivered to reception", "1x Parcel", false, "", false, Constants.DELIVERY_DELIVERED));
        s.deliveries.put("DEL-882", makeDelivery(c2, completed.assignmentId, driver, "+91 98111 00002", false, "Dock B", "2x Crates", false, "", false, Constants.DELIVERY_DELIVERED));
        s.deliveries.put("DEL-883", makeDelivery(c3, completed.assignmentId, driver, "+91 98111 00003", false, "Gate security", "1x Box", false, "", false, Constants.DELIVERY_DELIVERED));

        s.assignments.add(primary);
        s.assignments.add(upcoming);
        s.assignments.add(completed);

        ChargingAssignment charging = new ChargingAssignment();
        charging.chargingId = "CHG-CS0107";
        charging.driverId = driver.uid;
        charging.vehicleId = vehicle.vehicleId;
        charging.stationId = "CS0107";
        charging.stationName = "VoltFleet Charging Hub – CS0107";
        charging.stationAddress = "Nehru Place EV Bay, New Delhi";
        charging.chargerId = "CS0107 • AC Level 2 / CCS2";
        charging.chargerType = "AC Level 2";
        charging.chargerAvailability = "AVAILABLE • 2/4 Bays Open";
        charging.latitude = 28.5494;
        charging.longitude = 77.2519;
        charging.targetSOC = 85;
        charging.scheduledStartTime = "12:15 PM";
        charging.scheduledEndTime = "12:56 PM";
        charging.estimatedDurationMinutes = 41;
        charging.chargingCostRs = 59.88;
        charging.status = Constants.CHARGING_ASSIGNED;
        charging.syncState = Constants.SYNC_SYNCED;
        s.chargingAssignment = charging;

        s.notifications.add(makeNotif("NTF-101", driver.uid,
                "New Optimized Assignment: ASN-DR0001-01",
                "4 stops assigned on VH00001 (MH53EV5552) • 18.0 km, predicted arrival SOC 51%.",
                Constants.NOTIF_ASSIGNMENT, primary.assignmentId, null, null, now - 10 * 60_000L, false));
        s.notifications.add(makeNotif("NTF-102", driver.uid,
                "Smart Charging Window Scheduled",
                "Station CS0107 reserved after current route to reach 85% SOC.",
                Constants.NOTIF_CHARGING, null, null, charging.chargingId, now - 25 * 60_000L, false));
        s.notifications.add(makeNotif("NTF-103", driver.uid,
                "Maintenance Notice: Brake Inspection",
                "Fleet Manager MGR001 flagged VH00001 for routine brake inspection after shift.",
                Constants.NOTIF_BATTERY, primary.assignmentId, null, null, now - 40 * 60_000L, true));

        LiveLocation loc = new LiveLocation();
        loc.driverId = driver.driverId;
        loc.vehicleId = vehicle.vehicleId;
        loc.latitude = 28.6139;
        loc.longitude = 77.2090;
        loc.batterySOC = vehicle.currentSOC;
        loc.timestamp = now;
        loc.syncState = Constants.SYNC_SYNCED;
        s.latestLocation = loc;

        this.state = s;
        persist();
    }

    private DeliveryStop makeStop(int order, String orderId, String deliveryId, String customer,
                                  String address, double lat, double lng, String eta, String status) {
        DeliveryStop stop = new DeliveryStop();
        stop.stopOrder = order;
        stop.orderId = orderId;
        stop.deliveryId = deliveryId;
        stop.customerName = customer;
        stop.address = address;
        stop.latitude = lat;
        stop.longitude = lng;
        stop.etaText = eta;
        stop.status = status;
        return stop;
    }

    private Delivery makeDelivery(DeliveryStop stop, String assignmentId, User driver, String phone,
                                  boolean phoneAuthorized, String instructions, String pkg,
                                  boolean otpRequired, String otp, boolean podRequired, String status) {
        Delivery d = new Delivery();
        d.deliveryId = stop.deliveryId;
        d.orderId = stop.orderId;
        d.assignmentId = assignmentId;
        d.driverId = driver.uid;
        d.organizationId = driver.organizationId;
        d.customerName = stop.customerName;
        d.customerPhone = phone;
        d.phoneAuthorized = phoneAuthorized;
        d.deliveryAddress = stop.address;
        d.deliveryInstructions = instructions;
        d.packageInfo = pkg;
        d.etaText = stop.etaText;
        d.latitude = stop.latitude;
        d.longitude = stop.longitude;
        d.otpRequired = otpRequired;
        d.expectedOtp = otp;
        d.podPhotoRequired = podRequired;
        d.status = status;
        d.syncState = Constants.SYNC_SYNCED;
        return d;
    }

    private AppNotification makeNotif(String id, String recipientId, String title, String body,
                                      String type, String assignmentId, String deliveryId,
                                      String chargingId, long createdAt, boolean read) {
        AppNotification n = new AppNotification();
        n.notificationId = id;
        n.recipientId = recipientId;
        n.title = title;
        n.body = body;
        n.type = type;
        n.assignmentId = assignmentId;
        n.deliveryId = deliveryId;
        n.chargingId = chargingId;
        n.createdAt = createdAt;
        n.read = read;
        return n;
    }

    public synchronized StoreState getState() {
        return state;
    }

    public synchronized void persist() {
        prefs.edit().putString(KEY_STATE, gson.toJson(state)).apply();
    }
}
