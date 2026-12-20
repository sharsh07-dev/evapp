package com.voltops.driver.firebase;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.models.AppNotification;
import com.voltops.driver.notifications.NotificationsActivity;
import com.voltops.driver.routes.RouteDetailsActivity;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.SessionManager;

import java.util.Map;
import java.util.UUID;

public class VoltOpsMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        SessionManager session = new SessionManager(this);
        session.saveFcmToken(token);
        VoltOpsApplication app = (VoltOpsApplication) getApplicationContext();
        if (app != null && app.getRepository() != null) {
            app.getRepository().registerFcmToken(token);
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Map<String, String> data = remoteMessage.getData();
        String title = remoteMessage.getNotification() != null && remoteMessage.getNotification().getTitle() != null
                ? remoteMessage.getNotification().getTitle()
                : data.getOrDefault("title", "VoltOps Dispatch Update");
        String body = remoteMessage.getNotification() != null && remoteMessage.getNotification().getBody() != null
                ? remoteMessage.getNotification().getBody()
                : data.getOrDefault("body", "Open VoltOps Driver to view your latest update.");
        String type = data.getOrDefault("type", Constants.NOTIF_ASSIGNMENT);
        String assignmentId = data.get("assignmentId");

        AppNotification notification = new AppNotification();
        notification.notificationId = "NTF-" + UUID.randomUUID().toString().substring(0, 8);
        notification.title = title;
        notification.body = body;
        notification.type = type;
        notification.assignmentId = assignmentId;
        notification.deliveryId = data.get("deliveryId");
        notification.chargingId = data.get("chargingId");
        notification.createdAt = System.currentTimeMillis();
        notification.read = false;

        VoltOpsApplication app = (VoltOpsApplication) getApplicationContext();
        if (app != null && app.getRepository() != null) {
            app.getRepository().ingestIncomingNotification(notification);
        }

        showSystemNotification(title, body, assignmentId);
    }

    private void showSystemNotification(String title, String body, String assignmentId) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        String channelId = getString(R.string.channel_assignments_id);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    getString(R.string.channel_assignments_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            nm.createNotificationChannel(channel);
        }

        Intent tapIntent;
        if (assignmentId != null && !assignmentId.isEmpty()) {
            tapIntent = new Intent(this, RouteDetailsActivity.class);
            tapIntent.putExtra(Constants.EXTRA_ASSIGNMENT_ID, assignmentId);
        } else {
            tapIntent = new Intent(this, NotificationsActivity.class);
        }
        tapIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                (int) (System.currentTimeMillis() % 10000),
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_charging)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        nm.notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), builder.build());
    }
}
