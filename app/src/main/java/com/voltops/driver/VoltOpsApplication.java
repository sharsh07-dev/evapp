package com.voltops.driver;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.voltops.driver.data.DriverRepository;

public class VoltOpsApplication extends Application {
    private DriverRepository repository;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
        repository = new DriverRepository(this);
    }

    public DriverRepository getRepository() {
        return repository;
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel trackingChannel = new NotificationChannel(
                getString(R.string.channel_tracking_id),
                getString(R.string.channel_tracking_name),
                NotificationManager.IMPORTANCE_LOW
        );
        trackingChannel.setDescription("Persistent notification while sharing active VoltOps route GPS.");

        NotificationChannel alertsChannel = new NotificationChannel(
                getString(R.string.channel_assignments_id),
                getString(R.string.channel_assignments_name),
                NotificationManager.IMPORTANCE_HIGH
        );
        alertsChannel.setDescription("Dispatch assignments, route changes, battery and charging alerts.");

        nm.createNotificationChannel(trackingChannel);
        nm.createNotificationChannel(alertsChannel);
    }
}
