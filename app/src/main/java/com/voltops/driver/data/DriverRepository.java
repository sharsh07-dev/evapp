package com.voltops.driver.data;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.storage.StorageReference;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.voltops.driver.firebase.FirebaseRuntime;
import com.voltops.driver.firebase.FirestoreCollections;
import com.voltops.driver.models.AppNotification;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.ChargingAssignment;
import com.voltops.driver.models.Delivery;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.LiveLocation;
import com.voltops.driver.models.OfflinePendingAction;
import com.voltops.driver.models.OperationalAlert;
import com.voltops.driver.models.User;
import com.voltops.driver.models.Vehicle;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.NetworkMonitor;
import com.voltops.driver.utils.SessionManager;

import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DriverRepository {
    private static final String TAG = "VoltOpsRepo";

    public interface AuthCallback {
        void onSuccess(User driver);
        void onError(String message);
    }

    public interface ActionCallback {
        void onResult(boolean ok, String message);
    }

    private final Context appContext;
    private final FirebaseRuntime firebaseRuntime;
    private final SessionManager sessionManager;
    private final NetworkMonitor networkMonitor;
    private final OfflineSyncQueue syncQueue;
    private final LocalOperationalStore localStore;
    private final Gson gson = new Gson();

    private final MutableLiveData<User> driverLive = new MutableLiveData<>();
    private final MutableLiveData<Vehicle> vehicleLive = new MutableLiveData<>();
    private final MutableLiveData<List<Assignment>> assignmentsLive = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<ChargingAssignment> chargingLive = new MutableLiveData<>();
    private final MutableLiveData<List<AppNotification>> notificationsLive = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<LiveLocation> locationLive = new MutableLiveData<>();

    private final List<ListenerRegistration> activeListeners = new ArrayList<>();

    public DriverRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.firebaseRuntime = new FirebaseRuntime(appContext);
        this.sessionManager = new SessionManager(appContext);
        this.networkMonitor = new NetworkMonitor(appContext);
        this.syncQueue = new OfflineSyncQueue(appContext);
        this.localStore = new LocalOperationalStore(appContext);

        publishAllFromLocalStore();
        networkMonitor.getOnlineLiveData().observeForever(online -> {
            if (Boolean.TRUE.equals(online)) {
                flushOfflineQueue();
            }
        });
    }

    private void publishAllFromLocalStore() {
        LocalOperationalStore.StoreState s = localStore.getState();
        reconcileStopStatuses(s);
        driverLive.postValue(s.driver);
        vehicleLive.postValue(s.vehicle);
        assignmentsLive.postValue(new ArrayList<>(s.assignments));
        chargingLive.postValue(s.chargingAssignment);
        notificationsLive.postValue(new ArrayList<>(s.notifications));
        locationLive.postValue(s.latestLocation);
    }

    private void reconcileStopStatuses(LocalOperationalStore.StoreState s) {
        if (s.assignments == null || s.deliveries == null) return;
        for (Assignment a : s.assignments) {
            if (a.orderedStops == null) continue;
            for (DeliveryStop stop : a.orderedStops) {
                Delivery d = s.deliveries.get(stop.deliveryId);
                if (d != null && d.status != null && !d.status.isEmpty()) {
                    stop.status = d.status;
                }
            }
        }
    }

    public boolean isFirebaseConnected() {
        return firebaseRuntime.isFirebaseEnabled();
    }

    public boolean isLiveFirebaseSession() {
        return firebaseRuntime.isFirebaseEnabled() && !sessionManager.isDemoSession();
    }

    public SessionManager getSessionManager() { return sessionManager; }
    public NetworkMonitor getNetworkMonitor() { return networkMonitor; }
    public OfflineSyncQueue getSyncQueue() { return syncQueue; }

    public LiveData<User> getDriverLive() { return driverLive; }
    public LiveData<Vehicle> getVehicleLive() { return vehicleLive; }
    public LiveData<List<Assignment>> getAssignmentsLive() { return assignmentsLive; }
    public LiveData<ChargingAssignment> getChargingLive() { return chargingLive; }
    public LiveData<List<AppNotification>> getNotificationsLive() { return notificationsLive; }
    public LiveData<LiveLocation> getLocationLive() { return locationLive; }

    public boolean isAuthenticated() {
        if (sessionManager.isDemoSession() && sessionManager.isLoggedIn()) {
            return true;
        }
        if (firebaseRuntime.isFirebaseEnabled()) {
            return firebaseRuntime.getAuth().getCurrentUser() != null && sessionManager.isLoggedIn();
        }
        return sessionManager.isLoggedIn();
    }

    public void signIn(String identifier, String password, AuthCallback callback) {
        if (identifier == null || identifier.trim().isEmpty()) {
            callback.onError("Please enter your Driver ID (e.g. DR0001) or registered email.");
            return;
        }
        if (password == null || password.trim().length() < 6) {
            callback.onError("Password must be at least 6 characters.");
            return;
        }

        String cleanId = identifier.trim();
        if (firebaseRuntime.isFirebaseEnabled()) {
            if (cleanId.contains("@")) {
                firebaseRuntime.getAuth()
                        .signInWithEmailAndPassword(cleanId, password)
                        .addOnSuccessListener(result -> verifyDriverRoleAndStartSync(result.getUser(), callback))
                        .addOnFailureListener(err -> callback.onError(err.getLocalizedMessage() != null
                                ? err.getLocalizedMessage() : "Authentication failed."));
            } else {
                // Support ev_management Driver ID login (e.g. DR0001) by resolving email from Firestore
                String upperId = cleanId.toUpperCase(java.util.Locale.ROOT);
                firebaseRuntime.getFirestore()
                        .collection(Constants.COL_USERS)
                        .whereEqualTo("driver_id", upperId)
                        .limit(1)
                        .get()
                        .addOnSuccessListener(snap -> {
                            if (!snap.isEmpty()) {
                                String email = snap.getDocuments().get(0).getString("email");
                                if (email != null && !email.isEmpty()) {
                                    signInWithResolvedEmail(email, password, callback);
                                    return;
                                }
                            }
                            firebaseRuntime.getFirestore()
                                    .collection(Constants.COL_DRIVERS)
                                    .document(upperId)
                                    .get()
                                    .addOnSuccessListener(drvDoc -> {
                                        String email = drvDoc.exists() ? drvDoc.getString("email") : null;
                                        if (email != null && !email.isEmpty()) {
                                            signInWithResolvedEmail(email, password, callback);
                                        } else {
                                            callback.onError("Driver ID " + upperId + " not found. Sign in with registered email.");
                                        }
                                    })
                                    .addOnFailureListener(e -> callback.onError("Driver lookup failed: " + e.getMessage()));
                        })
                        .addOnFailureListener(e -> callback.onError("Driver lookup failed: " + e.getMessage()));
            }
            return;
        }

        User demoDriver = localStore.getState().driver;
        boolean matchesUser = cleanId.equalsIgnoreCase(demoDriver.email)
                || cleanId.equalsIgnoreCase(demoDriver.driverId)
                || cleanId.replaceAll("\\s+", "").equals(demoDriver.phone.replaceAll("\\s+", ""))
                || cleanId.equalsIgnoreCase("driver@voltops.io");
        if (matchesUser && ("Driver@123".equals(password) || "voltops123".equals(password) || "demo123".equals(password))) {
            sessionManager.setLoggedIn(demoDriver.uid, true);
            sessionManager.setOnDuty(demoDriver.onDuty);
            publishAllFromLocalStore();
            callback.onSuccess(demoDriver);
        } else {
            callback.onError("Invalid driver credentials. Demo: DR0001 / Driver@123");
        }
    }

    private void signInWithResolvedEmail(String email, String password, AuthCallback callback) {
        firebaseRuntime.getAuth()
                .signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> verifyDriverRoleAndStartSync(result.getUser(), callback))
                .addOnFailureListener(err -> callback.onError(err.getLocalizedMessage() != null
                        ? err.getLocalizedMessage() : "Authentication failed."));
    }

    public void signInDemoDriver(AuthCallback callback) {
        localStore.resetToSeed();
        User demoDriver = localStore.getState().driver;
        sessionManager.setLoggedIn(demoDriver.uid, true);
        sessionManager.setOnDuty(demoDriver.onDuty);
        publishAllFromLocalStore();
        callback.onSuccess(demoDriver);
    }

    private void verifyDriverRoleAndStartSync(FirebaseUser fbUser, AuthCallback callback) {
        if (fbUser == null) {
            callback.onError("Unable to retrieve authenticated user.");
            return;
        }
        firebaseRuntime.getFirestore()
                .collection(Constants.COL_USERS)
                .document(fbUser.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        completeDriverVerification(fbUser, FirestoreCollections.toUser(doc), callback);
                        return;
                    }
                    // Fallback: check ev_management 'drivers' collection by email
                    String email = fbUser.getEmail();
                    if (email != null && !email.isEmpty()) {
                        firebaseRuntime.getFirestore()
                                .collection(Constants.COL_DRIVERS)
                                .whereEqualTo("email", email)
                                .limit(1)
                                .get()
                                .addOnSuccessListener(snap -> {
                                    if (!snap.isEmpty()) {
                                        User u = FirestoreCollections.toUser(snap.getDocuments().get(0));
                                        u.uid = fbUser.getUid();
                                        completeDriverVerification(fbUser, u, callback);
                                    } else {
                                        firebaseRuntime.getAuth().signOut();
                                        callback.onError("Driver profile not provisioned in Firestore (users/" + fbUser.getUid() + ").");
                                    }
                                })
                                .addOnFailureListener(e -> callback.onError("Driver lookup failed: " + e.getMessage()));
                    } else {
                        firebaseRuntime.getAuth().signOut();
                        callback.onError("Driver profile not provisioned in Firestore.");
                    }
                })
                .addOnFailureListener(e -> callback.onError("Failed to verify driver role: " + e.getMessage()));
    }

    private void completeDriverVerification(FirebaseUser fbUser, User user, AuthCallback callback) {
        if (!Constants.ROLE_DRIVER.equals(user.role) || !user.active) {
            firebaseRuntime.getAuth().signOut();
            callback.onError("Access denied: Only active DRIVER accounts may access VoltOps Driver.");
            return;
        }
        localStore.getState().driver = user;
        localStore.getState().assignments = new ArrayList<>();
        localStore.getState().deliveries = new HashMap<>();
        localStore.getState().notifications = new ArrayList<>();
        localStore.getState().chargingAssignment = null;
        localStore.persist();

        sessionManager.setLoggedIn(fbUser.getUid(), false);
        sessionManager.setOnDuty(user.onDuty);
        fetchAndRegisterFcmToken();
        startRealtimeListeners(fbUser.getUid());
        publishAllFromLocalStore();
        callback.onSuccess(user);
    }

    private void fetchAndRegisterFcmToken() {
        try {
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
                if (token != null && !token.isEmpty()) {
                    sessionManager.saveFcmToken(token);
                    registerFcmToken(token);
                }
            });
        } catch (Exception e) {
            Log.w(TAG, "FCM token fetch skipped: " + e.getMessage());
        }
    }

    public void sendPasswordReset(String email, ActionCallback callback) {
        if (email == null || !email.contains("@")) {
            callback.onResult(false, "Enter a valid registered email address.");
            return;
        }
        if (firebaseRuntime.isFirebaseEnabled()) {
            firebaseRuntime.getAuth().sendPasswordResetEmail(email.trim())
                    .addOnSuccessListener(unused -> callback.onResult(true, "Password reset email sent to " + email))
                    .addOnFailureListener(e -> callback.onResult(false, e.getMessage()));
        } else {
            callback.onResult(true, "Local Demo Mode: Password reset would be sent to " + email);
        }
    }

    public void startRealtimeListenersIfNeeded() {
        if (isLiveFirebaseSession() && isAuthenticated()) {
            if (activeListeners.isEmpty()) {
                fetchAndRegisterFcmToken();
                startRealtimeListeners(sessionManager.getDriverUid());
            }
        }
    }

    private void startRealtimeListeners(String driverUid) {
        stopRealtimeListeners();
        if (!firebaseRuntime.isFirebaseEnabled() || driverUid == null) return;

        // 1. Driver Profile listener
        activeListeners.add(firebaseRuntime.getFirestore()
                .collection(Constants.COL_USERS)
                .document(driverUid)
                .addSnapshotListener((doc, error) -> {
                    if (error != null || doc == null || !doc.exists()) return;
                    User user = FirestoreCollections.toUser(doc);
                    localStore.getState().driver = user;
                    localStore.persist();
                    sessionManager.setOnDuty(user.onDuty);
                    driverLive.postValue(user);
                }));

        // 2. Assigned Vehicle listener (supports VoltOps assignedDriverId & ev_management driver_id)
        activeListeners.add(firebaseRuntime.getFirestore()
                .collection(Constants.COL_VEHICLES)
                .whereEqualTo("assignedDriverId", driverUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null || snapshots.isEmpty()) return;
                    Vehicle v = FirestoreCollections.toVehicle(snapshots.getDocuments().get(0));
                    localStore.getState().vehicle = v;
                    localStore.persist();
                    vehicleLive.postValue(v);
                }));
        String driverCode = localStore.getState().driver != null ? localStore.getState().driver.driverId : null;
        if (driverCode != null && !driverCode.isEmpty()) {
            activeListeners.add(firebaseRuntime.getFirestore()
                    .collection(Constants.COL_VEHICLES)
                    .whereEqualTo("driver_id", driverCode)
                    .addSnapshotListener((snapshots, error) -> {
                        if (error != null || snapshots == null || snapshots.isEmpty()) return;
                        Vehicle v = FirestoreCollections.toVehicle(snapshots.getDocuments().get(0));
                        localStore.getState().vehicle = v;
                        localStore.persist();
                        vehicleLive.postValue(v);
                    }));

            // Also listen to ev_management 'trips' collection keyed by driver_id (e.g. DR0001)
            activeListeners.add(firebaseRuntime.getFirestore()
                    .collection(Constants.COL_TRIPS)
                    .whereEqualTo("driver_id", driverCode)
                    .addSnapshotListener((snapshots, error) -> {
                        if (error != null || snapshots == null || snapshots.isEmpty()) return;
                        mergeAssignmentDocs(snapshots.getDocuments());
                    }));
        }

        // 3. Assignments listener (sorted in Java so no composite index is required upfront)
        activeListeners.add(firebaseRuntime.getFirestore()
                .collection(Constants.COL_ASSIGNMENTS)
                .whereEqualTo("driverId", driverUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) {
                        if (error != null) Log.w(TAG, "Assignments listener error: " + error.getMessage());
                        return;
                    }
                    mergeAssignmentDocs(snapshots.getDocuments());
                }));

        // 4. Deliveries listener
        activeListeners.add(firebaseRuntime.getFirestore()
                .collection(Constants.COL_DELIVERIES)
                .whereEqualTo("driverId", driverUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Delivery d = FirestoreCollections.toDelivery(doc);
                        localStore.getState().deliveries.put(d.deliveryId, d);
                    }
                    reconcileStopStatuses(localStore.getState());
                    localStore.persist();
                    assignmentsLive.postValue(new ArrayList<>(localStore.getState().assignments));
                }));

        // 5. Charging Assignment listener
        activeListeners.add(firebaseRuntime.getFirestore()
                .collection(Constants.COL_CHARGING_ASSIGNMENTS)
                .whereEqualTo("driverId", driverUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null || snapshots.isEmpty()) return;
                    ChargingAssignment chg = FirestoreCollections.toCharging(snapshots.getDocuments().get(0));
                    localStore.getState().chargingAssignment = chg;
                    localStore.persist();
                    chargingLive.postValue(chg);
                }));

        // 6. Notifications listener
        activeListeners.add(firebaseRuntime.getFirestore()
                .collection(Constants.COL_NOTIFICATIONS)
                .whereEqualTo("recipientId", driverUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    List<AppNotification> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        list.add(FirestoreCollections.toNotification(doc));
                    }
                    Collections.sort(list, (a, b) -> Long.compare(b.createdAt, a.createdAt));
                    localStore.getState().notifications = list;
                    localStore.persist();
                    notificationsLive.postValue(list);
                }));
    }

    private void mergeAssignmentDocs(List<DocumentSnapshot> docs) {
        Map<String, Assignment> byId = new HashMap<>();
        if (localStore.getState().assignments != null) {
            for (Assignment existing : localStore.getState().assignments) {
                byId.put(existing.assignmentId, existing);
            }
        }
        for (DocumentSnapshot doc : docs) {
            Assignment a = FirestoreCollections.toAssignment(doc);
            byId.put(a.assignmentId, a);
            if (a.orderedStops != null) {
                for (DeliveryStop stop : a.orderedStops) {
                    if (!localStore.getState().deliveries.containsKey(stop.deliveryId)) {
                        Delivery fallback = new Delivery();
                        fallback.deliveryId = stop.deliveryId;
                        fallback.orderId = stop.orderId;
                        fallback.assignmentId = a.assignmentId;
                        fallback.driverId = a.driverId;
                        fallback.organizationId = a.organizationId;
                        fallback.customerName = stop.customerName;
                        fallback.deliveryAddress = stop.address;
                        fallback.etaText = stop.etaText;
                        fallback.latitude = stop.latitude;
                        fallback.longitude = stop.longitude;
                        fallback.status = stop.status;
                        fallback.syncState = Constants.SYNC_SYNCED;
                        localStore.getState().deliveries.put(stop.deliveryId, fallback);
                    }
                }
            }
        }
        List<Assignment> merged = new ArrayList<>(byId.values());
        Collections.sort(merged, (a, b) -> Long.compare(b.publishedAt, a.publishedAt));
        localStore.getState().assignments = merged;
        reconcileStopStatuses(localStore.getState());
        localStore.persist();
        assignmentsLive.postValue(new ArrayList<>(merged));
    }

    public void stopRealtimeListeners() {
        for (ListenerRegistration reg : activeListeners) {
            reg.remove();
        }
        activeListeners.clear();
    }

    public void logout() {
        stopRealtimeListeners();
        sessionManager.clearSession();
        if (firebaseRuntime.isFirebaseEnabled()) {
            firebaseRuntime.getAuth().signOut();
        }
    }

    public void setDutyStatus(boolean onDuty) {
        if (localStore.getState().driver != null) {
            localStore.getState().driver.onDuty = onDuty;
            localStore.persist();
        }
        sessionManager.setOnDuty(onDuty);
        publishAllFromLocalStore();
        if (isLiveFirebaseSession() && sessionManager.getDriverUid() != null) {
            Map<String, Object> updates = new HashMap<>();
            updates.put("onDuty", onDuty);
            updates.put("updatedAt", FieldValue.serverTimestamp());
            firebaseRuntime.getFirestore()
                    .collection(Constants.COL_USERS)
                    .document(sessionManager.getDriverUid())
                    .update(updates);
        }
    }

    public Assignment getAssignmentById(String assignmentId) {
        if (assignmentId == null) return null;
        for (Assignment a : localStore.getState().assignments) {
            if (assignmentId.equals(a.assignmentId)) return a;
        }
        return null;
    }

    public Assignment getPrimaryOrActiveAssignment() {
        String activeId = sessionManager.getActiveRouteId();
        if (activeId != null) {
            Assignment active = getAssignmentById(activeId);
            if (active != null && Constants.ASSIGNMENT_IN_PROGRESS.equals(active.status)) {
                return active;
            }
        }
        for (Assignment a : localStore.getState().assignments) {
            if (Constants.ASSIGNMENT_IN_PROGRESS.equals(a.status)) return a;
        }
        for (Assignment a : localStore.getState().assignments) {
            if (Constants.ASSIGNMENT_ACCEPTED.equals(a.status) || Constants.ASSIGNMENT_NEW.equals(a.status)) {
                return a;
            }
        }
        return null;
    }

    public Delivery getDeliveryById(String deliveryId) {
        if (deliveryId == null) return null;
        return localStore.getState().deliveries.get(deliveryId);
    }

    public void acceptAssignment(String assignmentId, ActionCallback callback) {
        Assignment a = getAssignmentById(assignmentId);
        if (a == null) {
            callback.onResult(false, "Assignment not found.");
            return;
        }
        a.status = Constants.ASSIGNMENT_ACCEPTED;
        a.acceptedAt = System.currentTimeMillis();
        boolean online = networkMonitor.isCurrentlyOnline();
        a.syncState = (isLiveFirebaseSession() && !online) ? Constants.SYNC_PENDING : Constants.SYNC_SYNCED;
        localStore.persist();
        publishAllFromLocalStore();

        if (isLiveFirebaseSession()) {
            Map<String, Object> payload = FirestoreCollections.assignmentAcceptPayload(Constants.ASSIGNMENT_ACCEPTED);
            if (online) {
                firebaseRuntime.getFirestore().collection(Constants.COL_ASSIGNMENTS)
                        .document(assignmentId).update(payload)
                        .addOnFailureListener(e -> syncQueue.enqueueAction("ACCEPT_" + assignmentId, "ASSIGNMENT_ACCEPT",
                                Constants.COL_ASSIGNMENTS, assignmentId, Map.of("status", Constants.ASSIGNMENT_ACCEPTED)));
            } else {
                syncQueue.enqueueAction("ACCEPT_" + assignmentId, "ASSIGNMENT_ACCEPT",
                        Constants.COL_ASSIGNMENTS, assignmentId, Map.of("status", Constants.ASSIGNMENT_ACCEPTED));
            }
        } else if (!online) {
            syncQueue.enqueueAction("ACCEPT_" + assignmentId, "ASSIGNMENT_ACCEPT",
                    Constants.COL_ASSIGNMENTS, assignmentId, Map.of("status", Constants.ASSIGNMENT_ACCEPTED));
        }

        if (!isLiveFirebaseSession()) {
            addLocalNotification("Assignment Accepted",
                    assignmentId + " accepted. Proceed to Route Details when ready to depart.",
                    Constants.NOTIF_ASSIGNMENT, assignmentId, null, null);
        }
        callback.onResult(true, "Assignment " + assignmentId + " accepted.");
    }

    public void startRoute(String assignmentId, ActionCallback callback) {
        Assignment a = getAssignmentById(assignmentId);
        if (a == null) {
            callback.onResult(false, "Assignment not found.");
            return;
        }
        if (Constants.ASSIGNMENT_NEW.equals(a.status)) {
            a.acceptedAt = System.currentTimeMillis();
        }
        a.status = Constants.ASSIGNMENT_IN_PROGRESS;
        a.startedAt = System.currentTimeMillis();
        a.routeRevised = false;
        if (localStore.getState().vehicle != null) {
            localStore.getState().vehicle.status = "ON_ROUTE";
        }
        if (localStore.getState().driver != null) {
            localStore.getState().driver.onDuty = true;
        }
        sessionManager.setOnDuty(true);
        sessionManager.setActiveRouteId(assignmentId);

        boolean online = networkMonitor.isCurrentlyOnline();
        a.syncState = online ? Constants.SYNC_SYNCED : Constants.SYNC_PENDING;
        localStore.persist();
        publishAllFromLocalStore();

        if (isLiveFirebaseSession()) {
            Map<String, Object> payload = FirestoreCollections.assignmentStartPayload(Constants.ASSIGNMENT_IN_PROGRESS);
            if (online) {
                firebaseRuntime.getFirestore().collection(Constants.COL_ASSIGNMENTS)
                        .document(assignmentId).update(payload)
                        .addOnFailureListener(e -> syncQueue.enqueueAction("START_" + assignmentId, "ASSIGNMENT_START",
                                Constants.COL_ASSIGNMENTS, assignmentId, Map.of("status", Constants.ASSIGNMENT_IN_PROGRESS)));
            } else {
                syncQueue.enqueueAction("START_" + assignmentId, "ASSIGNMENT_START",
                        Constants.COL_ASSIGNMENTS, assignmentId, Map.of("status", Constants.ASSIGNMENT_IN_PROGRESS));
            }
        } else if (!online) {
            syncQueue.enqueueAction("START_" + assignmentId, "ASSIGNMENT_START",
                    Constants.COL_ASSIGNMENTS, assignmentId, Map.of("status", Constants.ASSIGNMENT_IN_PROGRESS));
        }

        callback.onResult(true, "Route started. Live GPS tracking active.");
    }

    public void updateDeliveryStatus(String deliveryId, String newStatus, String otpInput,
                                     String localPhotoPath, double lat, double lng,
                                     String failureReason, ActionCallback callback) {
        Delivery d = getDeliveryById(deliveryId);
        if (d == null) {
            callback.onResult(false, "Delivery order not found.");
            return;
        }

        if (Constants.DELIVERY_DELIVERED.equals(newStatus)) {
            if (d.otpRequired && (otpInput == null || !otpInput.trim().equals(d.expectedOtp))) {
                callback.onResult(false, "Invalid customer OTP. Required before completing delivery.");
                return;
            }
            if (d.podPhotoRequired && (localPhotoPath == null || localPhotoPath.isEmpty())) {
                callback.onResult(false, "Proof-of-delivery photo is required for this order.");
                return;
            }
        }

        if (Constants.DELIVERY_FAILED.equals(newStatus) && (failureReason == null || failureReason.trim().isEmpty())) {
            callback.onResult(false, "Please select or enter a failure reason.");
            return;
        }

        d.status = newStatus;
        d.localPhotoPath = localPhotoPath;
        d.deliveryTimestamp = System.currentTimeMillis();
        d.deliveryLatitude = lat;
        d.deliveryLongitude = lng;
        d.failureReason = failureReason;

        boolean online = networkMonitor.isCurrentlyOnline();
        d.syncState = online ? Constants.SYNC_SYNCED : Constants.SYNC_PENDING;

        Assignment parent = getAssignmentById(d.assignmentId);
        boolean allFinished = true;
        int remainingStops = 0;
        if (parent != null && parent.orderedStops != null) {
            for (DeliveryStop stop : parent.orderedStops) {
                if (deliveryId.equals(stop.deliveryId)) {
                    stop.status = newStatus;
                }
                if (!Constants.DELIVERY_DELIVERED.equals(stop.status)
                        && !Constants.DELIVERY_FAILED.equals(stop.status)) {
                    allFinished = false;
                    remainingStops++;
                }
            }
            if (!isLiveFirebaseSession()
                    && (Constants.DELIVERY_DELIVERED.equals(newStatus) || Constants.DELIVERY_FAILED.equals(newStatus))) {
                Vehicle v = localStore.getState().vehicle;
                if (v != null && parent.orderedStops.size() > 0) {
                    int dropPerStop = Math.max(3, (parent.startingSOC - parent.predictedArrivalSOC) / parent.orderedStops.size());
                    v.currentSOC = Math.max(8, v.currentSOC - dropPerStop);
                    v.estimatedRangeKm = Math.round(v.currentSOC * 1.18 * 10.0) / 10.0;
                    if (v.currentSOC <= 25) {
                        addLocalNotification("Low Battery Warning (" + v.currentSOC + "%)",
                                v.vehicleId + " reserve getting low. Check Smart Charging instructions.",
                                Constants.NOTIF_BATTERY, parent.assignmentId, null, null);
                    }
                }
            }
            if (allFinished && remainingStops == 0) {
                parent.status = Constants.ASSIGNMENT_COMPLETED;
                parent.completedAt = System.currentTimeMillis();
                if (localStore.getState().vehicle != null) {
                    localStore.getState().vehicle.status = "AVAILABLE_CHARGING_RECOMMENDED";
                }
                sessionManager.clearActiveRouteId();
                if (isLiveFirebaseSession() && online) {
                    firebaseRuntime.getFirestore().collection(Constants.COL_ASSIGNMENTS)
                            .document(parent.assignmentId)
                            .update(FirestoreCollections.assignmentCompletePayload(Constants.ASSIGNMENT_COMPLETED));
                } else if (!isLiveFirebaseSession()) {
                    addLocalNotification("Route Completed — Charging Recommended",
                            parent.assignmentId + " completed! Vehicle status updated.",
                            Constants.NOTIF_CHARGING, parent.assignmentId, null,
                            localStore.getState().chargingAssignment != null ? localStore.getState().chargingAssignment.chargingId : null);
                }
            }
        }

        localStore.persist();
        publishAllFromLocalStore();

        String idemKey = "DEL_" + deliveryId + "_" + newStatus;
        if (isLiveFirebaseSession()) {
            Map<String, Object> offlineSafePayload = new HashMap<>();
            offlineSafePayload.put("status", newStatus);
            offlineSafePayload.put("deliveryLatitude", lat);
            offlineSafePayload.put("deliveryLongitude", lng);
            if (failureReason != null) offlineSafePayload.put("failureReason", failureReason);

            if (online) {
                syncDeliveryToFirebase(d, localPhotoPath);
            } else {
                syncQueue.enqueueAction(idemKey, "DELIVERY_UPDATE", Constants.COL_DELIVERIES,
                        deliveryId, offlineSafePayload);
            }
        } else if (!online) {
            Map<String, Object> localPayload = new HashMap<>();
            localPayload.put("status", newStatus);
            localPayload.put("timestamp", d.deliveryTimestamp);
            localPayload.put("failureReason", failureReason);
            syncQueue.enqueueAction(idemKey, "DELIVERY_UPDATE", Constants.COL_DELIVERIES, deliveryId, localPayload);
        }

        if (Constants.DELIVERY_FAILED.equals(newStatus)) {
            reportOperationalIssue("DELIVERY_FAILED", parent != null ? parent.assignmentId : null,
                    null, failureReason, "Order " + d.orderId + " failed: " + failureReason, null);
        }

        callback.onResult(true, online
                ? "Order " + d.orderId + " updated to " + newStatus
                : "Saved offline (" + newStatus + "). Queued for sync.");
    }

    private void syncDeliveryToFirebase(Delivery d, String localPhotoPath) {
        if (!firebaseRuntime.isFirebaseEnabled()) return;
        if (localPhotoPath != null && !localPhotoPath.isEmpty()) {
            Uri fileUri = Uri.fromFile(new File(localPhotoPath));
            StorageReference ref = firebaseRuntime.getStorage().getReference()
                    .child("pod/" + d.assignmentId + "/" + d.deliveryId + ".jpg");
            ref.putFile(fileUri)
                    .continueWithTask(task -> ref.getDownloadUrl())
                    .addOnSuccessListener(uri -> {
                        d.proofOfDeliveryUrl = uri.toString();
                        localStore.persist();
                        firebaseRuntime.getFirestore().collection(Constants.COL_DELIVERIES)
                                .document(d.deliveryId)
                                .update(FirestoreCollections.deliveryUpdatePayload(
                                        d.status, d.proofOfDeliveryUrl, d.deliveryLatitude, d.deliveryLongitude, d.failureReason));
                    })
                    .addOnFailureListener(e -> Log.w(TAG, "POD upload failed; updating status anyway: " + e.getMessage()));
        } else {
            firebaseRuntime.getFirestore().collection(Constants.COL_DELIVERIES)
                    .document(d.deliveryId)
                    .update(FirestoreCollections.deliveryUpdatePayload(
                            d.status, d.proofOfDeliveryUrl, d.deliveryLatitude, d.deliveryLongitude, d.failureReason));
        }
    }

    public void updateLiveLocation(double lat, double lng, float speed, float heading) {
        User driver = localStore.getState().driver;
        Vehicle vehicle = localStore.getState().vehicle;
        String activeRouteId = sessionManager.getActiveRouteId();
        if (driver == null) return;

        LiveLocation loc = new LiveLocation();
        loc.driverId = driver.uid;
        loc.assignmentId = activeRouteId;
        loc.vehicleId = vehicle != null ? vehicle.vehicleId : driver.assignedVehicleId;
        loc.latitude = lat;
        loc.longitude = lng;
        loc.speed = speed;
        loc.heading = heading;
        loc.batterySOC = vehicle != null ? vehicle.currentSOC : 0;
        loc.timestamp = System.currentTimeMillis();

        boolean online = networkMonitor.isCurrentlyOnline();
        loc.syncState = online ? Constants.SYNC_SYNCED : Constants.SYNC_PENDING;

        if (vehicle != null) {
            vehicle.latitude = lat;
            vehicle.longitude = lng;
        }
        localStore.getState().latestLocation = loc;
        localStore.persist();
        locationLive.postValue(loc);
        if (vehicle != null) vehicleLive.postValue(vehicle);

        if (!online) {
            syncQueue.bufferLocation(loc);
            return;
        }

        if (isLiveFirebaseSession() && firebaseRuntime.getRealtimeDb() != null) {
            String rtdbKey = (driver.driverId != null && !driver.driverId.isEmpty()) ? driver.driverId : driver.uid;
            firebaseRuntime.getRealtimeDb()
                    .getReference(Constants.RTDB_LIVE_LOCATIONS)
                    .child(rtdbKey)
                    .setValue(FirestoreCollections.liveLocationPayload(loc, driver.driverId));
        }
    }

    public void updateChargingStatus(String newStatus, String issueReason, ActionCallback callback) {
        ChargingAssignment chg = localStore.getState().chargingAssignment;
        if (chg == null) {
            callback.onResult(false, "No charging assignment found.");
            return;
        }
        chg.status = newStatus;
        boolean online = networkMonitor.isCurrentlyOnline();
        chg.syncState = online ? Constants.SYNC_SYNCED : Constants.SYNC_PENDING;
        if (localStore.getState().vehicle != null) {
            if (Constants.CHARGING_CHARGING.equals(newStatus)) {
                localStore.getState().vehicle.chargingStatus = "CHARGING";
            } else if (Constants.CHARGING_COMPLETED.equals(newStatus)) {
                localStore.getState().vehicle.chargingStatus = "CHARGED";
            }
        }
        localStore.persist();
        publishAllFromLocalStore();

        if (isLiveFirebaseSession()) {
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", newStatus);
            updates.put("updatedAt", FieldValue.serverTimestamp());
            if (online) {
                firebaseRuntime.getFirestore().collection(Constants.COL_CHARGING_ASSIGNMENTS)
                        .document(chg.chargingId).update(updates);
            } else {
                syncQueue.enqueueAction("CHG_" + chg.chargingId + "_" + newStatus, "CHARGING_UPDATE",
                        Constants.COL_CHARGING_ASSIGNMENTS, chg.chargingId, Map.of("status", newStatus));
            }
        }

        if (Constants.CHARGING_UNAVAILABLE.equals(newStatus) || Constants.CHARGING_FAILED.equals(newStatus)) {
            reportOperationalIssue(newStatus, null, chg.chargingId,
                    issueReason != null ? issueReason : newStatus,
                    "Charger " + chg.chargerId + " at " + chg.stationName + ": " + issueReason,
                    callback);
            return;
        }
        callback.onResult(true, "Charging status updated to " + newStatus);
    }

    public void reportOperationalIssue(String category, String assignmentId, String chargingId,
                                       String reason, String message, ActionCallback callback) {
        User driver = localStore.getState().driver;
        Vehicle vehicle = localStore.getState().vehicle;
        if (driver == null) {
            if (callback != null) callback.onResult(false, "Driver session unavailable.");
            return;
        }

        OperationalAlert alert = new OperationalAlert();
        alert.alertId = "ALT-" + UUID.randomUUID().toString().substring(0, 8);
        alert.organizationId = driver.organizationId;
        alert.driverId = driver.uid;
        alert.vehicleId = vehicle != null ? vehicle.vehicleId : driver.assignedVehicleId;
        alert.assignmentId = assignmentId;
        alert.chargingId = chargingId;
        alert.category = category;
        alert.reason = reason;
        alert.message = message;
        alert.createdAt = System.currentTimeMillis();

        boolean online = networkMonitor.isCurrentlyOnline();
        alert.syncState = online ? Constants.SYNC_SYNCED : Constants.SYNC_PENDING;
        localStore.getState().alerts.add(0, alert);
        localStore.persist();

        if (!isLiveFirebaseSession()) {
            addLocalNotification("Alert Sent to Fleet Manager",
                    message, Constants.NOTIF_EMERGENCY, assignmentId, null, chargingId);
        }

        if (isLiveFirebaseSession()) {
            if (online) {
                firebaseRuntime.getFirestore().collection(Constants.COL_ALERTS)
                        .document(alert.alertId)
                        .set(FirestoreCollections.alertPayload(alert));
            } else {
                Map<String, Object> offlineAlert = new HashMap<>();
                offlineAlert.put("alertId", alert.alertId);
                offlineAlert.put("organizationId", alert.organizationId);
                offlineAlert.put("driverId", alert.driverId);
                offlineAlert.put("vehicleId", alert.vehicleId);
                offlineAlert.put("category", alert.category);
                offlineAlert.put("reason", alert.reason);
                offlineAlert.put("message", alert.message);
                syncQueue.enqueueAction("ALT_" + alert.alertId, "OPERATIONAL_ALERT",
                        Constants.COL_ALERTS, alert.alertId, offlineAlert);
            }
        } else if (!online) {
            syncQueue.enqueueAction("ALT_" + alert.alertId, "OPERATIONAL_ALERT",
                    Constants.COL_ALERTS, alert.alertId, alert);
        }

        if (callback != null) {
            callback.onResult(true, online
                    ? "Alert delivered to VoltOps dispatcher."
                    : "Alert saved offline and queued for dispatcher sync.");
        }
    }

    public void simulateDispatcherRouteUpdate(String assignmentId) {
        Assignment a = getAssignmentById(assignmentId);
        if (a == null || a.orderedStops == null || a.orderedStops.size() < 2) return;
        a.routeRevised = true;
        a.estimatedDurationMinutes = Math.max(20, a.estimatedDurationMinutes - 4);
        localStore.persist();
        publishAllFromLocalStore();
        addLocalNotification("Route Recalculated by Dispatcher",
                "VoltOps updated stop ETAs for " + a.assignmentId + " due to live traffic optimization.",
                Constants.NOTIF_ROUTE_CHANGE, a.assignmentId, null, null);
    }

    public void markNotificationRead(String notificationId) {
        for (AppNotification n : localStore.getState().notifications) {
            if (n.notificationId.equals(notificationId)) {
                n.read = true;
                break;
            }
        }
        localStore.persist();
        publishAllFromLocalStore();
        if (isLiveFirebaseSession() && networkMonitor.isCurrentlyOnline()) {
            firebaseRuntime.getFirestore().collection(Constants.COL_NOTIFICATIONS)
                    .document(notificationId).update("read", true);
        }
    }

    public void ingestIncomingNotification(AppNotification notification) {
        localStore.getState().notifications.add(0, notification);
        localStore.persist();
        publishAllFromLocalStore();
    }

    private void addLocalNotification(String title, String body, String type,
                                      String assignmentId, String deliveryId, String chargingId) {
        if (localStore.getState().driver == null) return;
        AppNotification n = new AppNotification();
        n.notificationId = "NTF-" + UUID.randomUUID().toString().substring(0, 8);
        n.recipientId = localStore.getState().driver.uid;
        n.title = title;
        n.body = body;
        n.type = type;
        n.assignmentId = assignmentId;
        n.deliveryId = deliveryId;
        n.chargingId = chargingId;
        n.createdAt = System.currentTimeMillis();
        n.read = false;
        localStore.getState().notifications.add(0, n);
        localStore.persist();
        publishAllFromLocalStore();
    }

    public void flushOfflineQueue() {
        if (!networkMonitor.isCurrentlyOnline()) return;

        List<OfflinePendingAction> actions = syncQueue.getPendingActionsSnapshot();
        Type mapType = new TypeToken<Map<String, Object>>() {}.getType();
        for (OfflinePendingAction action : actions) {
            if (isLiveFirebaseSession()) {
                Map<String, Object> payload = gson.fromJson(action.payloadJson, mapType);
                if (payload == null) payload = new HashMap<>();
                payload.put("syncedAt", FieldValue.serverTimestamp());
                if ("OPERATIONAL_ALERT".equals(action.actionType)) {
                    payload.put("createdAt", FieldValue.serverTimestamp());
                    firebaseRuntime.getFirestore()
                            .collection(action.targetCollection)
                            .document(action.documentId)
                            .set(payload, SetOptions.merge())
                            .addOnSuccessListener(unused -> syncQueue.markActionSynced(action.actionId));
                } else {
                    firebaseRuntime.getFirestore()
                            .collection(action.targetCollection)
                            .document(action.documentId)
                            .update(payload)
                            .addOnSuccessListener(unused -> syncQueue.markActionSynced(action.actionId));
                }
            } else {
                syncQueue.markActionSynced(action.actionId);
            }
        }

        List<LiveLocation> buffered = syncQueue.drainBufferedLocations();
        if (isLiveFirebaseSession() && firebaseRuntime.getRealtimeDb() != null && !buffered.isEmpty()) {
            LiveLocation latest = buffered.get(buffered.size() - 1);
            firebaseRuntime.getRealtimeDb()
                    .getReference(Constants.RTDB_LIVE_LOCATIONS)
                    .child(latest.driverId)
                    .setValue(FirestoreCollections.liveLocationPayload(latest));
        }

        for (Assignment a : localStore.getState().assignments) {
            a.syncState = Constants.SYNC_SYNCED;
        }
        for (Delivery d : localStore.getState().deliveries.values()) {
            d.syncState = Constants.SYNC_SYNCED;
        }
        localStore.persist();
        publishAllFromLocalStore();
    }

    public void registerFcmToken(String token) {
        if (!isLiveFirebaseSession() || token == null) return;
        String uid = sessionManager.getDriverUid();
        if (uid != null) {
            Map<String, Object> updates = new HashMap<>();
            updates.put("fcmToken", token);
            updates.put("updatedAt", FieldValue.serverTimestamp());
            firebaseRuntime.getFirestore().collection(Constants.COL_USERS)
                    .document(uid).update(updates);
        }
    }

    public void resetDemoScenario() {
        syncQueue.clearAll();
        localStore.resetToSeed();
        sessionManager.clearActiveRouteId();
        sessionManager.setOnDuty(true);
        publishAllFromLocalStore();
    }
}
