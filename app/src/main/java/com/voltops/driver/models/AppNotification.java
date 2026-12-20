package com.voltops.driver.models;

public class AppNotification {
    public String notificationId;
    public String recipientId;
    public String title;
    public String body;
    public String type;
    public String assignmentId;
    public String deliveryId;
    public String chargingId;
    public long createdAt;
    public boolean read;

    public AppNotification() {}
}
