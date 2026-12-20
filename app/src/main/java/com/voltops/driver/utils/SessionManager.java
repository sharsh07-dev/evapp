package com.voltops.driver.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "voltops_driver_session";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_DEMO_SESSION = "demo_session";
    private static final String KEY_DRIVER_UID = "driver_uid";
    private static final String KEY_ACTIVE_ROUTE_ID = "active_route_id";
    private static final String KEY_ON_DUTY = "on_duty";
    private static final String KEY_GPS_INTERVAL_MS = "gps_interval_ms";
    private static final String KEY_NOTIF_ASSIGNMENTS = "notif_assignments";
    private static final String KEY_NOTIF_BATTERY = "notif_battery";
    private static final String KEY_NOTIF_TRAFFIC = "notif_traffic";
    private static final String KEY_FCM_TOKEN = "fcm_token";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    public void setLoggedIn(String uid) {
        setLoggedIn(uid, false);
    }

    public void setLoggedIn(String uid, boolean demoSession) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putBoolean(KEY_DEMO_SESSION, demoSession)
                .putString(KEY_DRIVER_UID, uid)
                .apply();
    }

    public boolean isDemoSession() {
        return prefs.getBoolean(KEY_DEMO_SESSION, false);
    }

    public String getDriverUid() {
        return prefs.getString(KEY_DRIVER_UID, null);
    }

    public void setActiveRouteId(String assignmentId) {
        prefs.edit().putString(KEY_ACTIVE_ROUTE_ID, assignmentId).apply();
    }

    public String getActiveRouteId() {
        return prefs.getString(KEY_ACTIVE_ROUTE_ID, null);
    }

    public void clearActiveRouteId() {
        prefs.edit().remove(KEY_ACTIVE_ROUTE_ID).apply();
    }

    public void setOnDuty(boolean onDuty) {
        prefs.edit().putBoolean(KEY_ON_DUTY, onDuty).apply();
    }

    public boolean isOnDuty() {
        return prefs.getBoolean(KEY_ON_DUTY, false);
    }

    public long getGpsIntervalMs() {
        return prefs.getLong(KEY_GPS_INTERVAL_MS, Constants.DEFAULT_GPS_INTERVAL_MS);
    }

    public void setGpsIntervalMs(long intervalMs) {
        prefs.edit().putLong(KEY_GPS_INTERVAL_MS, Math.max(3000L, intervalMs)).apply();
    }

    public boolean isAssignmentNotifEnabled() {
        return prefs.getBoolean(KEY_NOTIF_ASSIGNMENTS, true);
    }

    public void setAssignmentNotifEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIF_ASSIGNMENTS, enabled).apply();
    }

    public boolean isBatteryNotifEnabled() {
        return prefs.getBoolean(KEY_NOTIF_BATTERY, true);
    }

    public void setBatteryNotifEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIF_BATTERY, enabled).apply();
    }

    public boolean isTrafficNotifEnabled() {
        return prefs.getBoolean(KEY_NOTIF_TRAFFIC, true);
    }

    public void setTrafficNotifEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIF_TRAFFIC, enabled).apply();
    }

    public void saveFcmToken(String token) {
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply();
    }

    public String getFcmToken() {
        return prefs.getString(KEY_FCM_TOKEN, null);
    }

    public void clearSession() {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, false)
                .putBoolean(KEY_DEMO_SESSION, false)
                .remove(KEY_DRIVER_UID)
                .remove(KEY_ACTIVE_ROUTE_ID)
                .putBoolean(KEY_ON_DUTY, false)
                .apply();
    }
}
