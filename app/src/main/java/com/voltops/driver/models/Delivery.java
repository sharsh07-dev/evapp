package com.voltops.driver.models;

public class Delivery {
    public String deliveryId;
    public String orderId;
    public String assignmentId;
    public String driverId;
    public String organizationId;
    public String customerName;
    public String customerPhone;
    public boolean phoneAuthorized;
    public String deliveryAddress;
    public String deliveryInstructions;
    public String packageInfo;
    public String etaText;
    public double latitude;
    public double longitude;
    public boolean otpRequired;
    public String expectedOtp;
    public boolean podPhotoRequired;
    public String status;
    public String proofOfDeliveryUrl;
    public String localPhotoPath;
    public long deliveryTimestamp;
    public double deliveryLatitude;
    public double deliveryLongitude;
    public String failureReason;
    public String syncState;

    public Delivery() {}
}
