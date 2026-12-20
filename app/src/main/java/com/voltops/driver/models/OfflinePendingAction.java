package com.voltops.driver.models;

public class OfflinePendingAction {
    public String actionId;
    public String idempotencyKey;
    public String actionType;
    public String targetCollection;
    public String documentId;
    public String payloadJson;
    public long createdAt;
    public int retryCount;
    public String status;

    public OfflinePendingAction() {}
}
