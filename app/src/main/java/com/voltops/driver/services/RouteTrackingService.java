package com.voltops.driver.services;

import android.Manifest;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.routes.RouteDetailsActivity;
import com.voltops.driver.utils.Constants;

public class RouteTrackingService extends Service {
    private static final int NOTIFICATION_ID = 4021;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private DriverRepository repository;
    private String activeAssignmentId;

    public static void start(Context context, String assignmentId) {
        Intent intent = new Intent(context, RouteTrackingService.class);
        intent.setAction(Constants.ACTION_START_TRACKING);
        intent.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignmentId);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void stop(Context context) {
        Intent intent = new Intent(context, RouteTrackingService.class);
        intent.setAction(Constants.ACTION_STOP_TRACKING);
        context.startService(intent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        VoltOpsApplication app = (VoltOpsApplication) getApplicationContext();
        repository = app.getRepository();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location last = result.getLastLocation();
                if (last != null && repository != null) {
                    repository.updateLiveLocation(
                            last.getLatitude(),
                            last.getLongitude(),
                            last.getSpeed(),
                            last.getBearing()
                    );
                }
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && Constants.ACTION_STOP_TRACKING.equals(intent.getAction())) {
            stopTrackingAndSelf();
            return START_NOT_STICKY;
        }

        if (intent != null && intent.hasExtra(Constants.EXTRA_ASSIGNMENT_ID)) {
            activeAssignmentId = intent.getStringExtra(Constants.EXTRA_ASSIGNMENT_ID);
        } else if (repository != null) {
            activeAssignmentId = repository.getSessionManager().getActiveRouteId();
        }

        if (activeAssignmentId == null || !hasLocationPermission() || (repository != null && !repository.isAuthenticated())) {
            stopTrackingAndSelf();
            return START_NOT_STICKY;
        }

        Notification notification = buildPersistentNotification(activeAssignmentId);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        requestLocationUpdates();
        return START_STICKY;
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationUpdates() {
        if (!hasLocationPermission()) {
            stopTrackingAndSelf();
            return;
        }
        long intervalMs = repository != null ? repository.getSessionManager().getGpsIntervalMs() : Constants.DEFAULT_GPS_INTERVAL_MS;
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
                .setMinUpdateIntervalMillis(Math.max(2000L, intervalMs / 2))
                .build();
        try {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
        } catch (SecurityException e) {
            stopTrackingAndSelf();
        }
    }

    private Notification buildPersistentNotification(String assignmentId) {
        Intent openRoute = new Intent(this, RouteDetailsActivity.class);
        openRoute.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignmentId);
        openRoute.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 101, openRoute, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, RouteTrackingService.class);
        stopIntent.setAction(Constants.ACTION_STOP_TRACKING);
        PendingIntent stopPending = PendingIntent.getService(
                this, 102, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, getString(R.string.channel_tracking_id))
                .setSmallIcon(R.drawable.ic_navigation)
                .setContentTitle("VoltOps Active Route Tracking")
                .setContentText("Sharing GPS telemetry for " + assignmentId)
                .setOngoing(true)
                .setContentIntent(contentIntent)
                .addAction(R.drawable.ic_warning, "Pause", stopPending)
                .build();
    }

    private void stopTrackingAndSelf() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
