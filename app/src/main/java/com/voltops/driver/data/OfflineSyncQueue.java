package com.voltops.driver.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.voltops.driver.models.LiveLocation;
import com.voltops.driver.models.OfflinePendingAction;
import com.voltops.driver.utils.Constants;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class OfflineSyncQueue {
    private static final String PREF_QUEUE = "voltops_offline_queue";
    private static final String KEY_ACTIONS = "pending_actions_json";
    private static final String KEY_LOCATIONS = "buffered_locations_json";
    private static final String KEY_COMPLETED_KEYS = "completed_idempotency_keys";

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();
    private final List<OfflinePendingAction> pendingActions = new ArrayList<>();
    private final List<LiveLocation> bufferedLocations = new ArrayList<>();
    private final List<String> completedKeys = new ArrayList<>();

    private final MutableLiveData<Integer> pendingCountLive = new MutableLiveData<>(0);
    private final MutableLiveData<List<OfflinePendingAction>> pendingListLive = new MutableLiveData<>(new ArrayList<>());

    public OfflineSyncQueue(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_QUEUE, Context.MODE_PRIVATE);
        loadFromDisk();
    }

    private synchronized void loadFromDisk() {
        String actionsJson = prefs.getString(KEY_ACTIONS, "[]");
        Type actionListType = new TypeToken<List<OfflinePendingAction>>() {}.getType();
        List<OfflinePendingAction> loadedActions = gson.fromJson(actionsJson, actionListType);
        if (loadedActions != null) {
            pendingActions.clear();
            pendingActions.addAll(loadedActions);
        }

        String locJson = prefs.getString(KEY_LOCATIONS, "[]");
        Type locListType = new TypeToken<List<LiveLocation>>() {}.getType();
        List<LiveLocation> loadedLocs = gson.fromJson(locJson, locListType);
        if (loadedLocs != null) {
            bufferedLocations.clear();
            bufferedLocations.addAll(loadedLocs);
        }

        String keysJson = prefs.getString(KEY_COMPLETED_KEYS, "[]");
        Type keyListType = new TypeToken<List<String>>() {}.getType();
        List<String> loadedKeys = gson.fromJson(keysJson, keyListType);
        if (loadedKeys != null) {
            completedKeys.clear();
            completedKeys.addAll(loadedKeys);
        }
        publish();
    }

    private synchronized void persist() {
        prefs.edit()
                .putString(KEY_ACTIONS, gson.toJson(pendingActions))
                .putString(KEY_LOCATIONS, gson.toJson(bufferedLocations))
                .putString(KEY_COMPLETED_KEYS, gson.toJson(completedKeys))
                .apply();
        publish();
    }

    private void publish() {
        pendingCountLive.postValue(pendingActions.size() + bufferedLocations.size());
        pendingListLive.postValue(new ArrayList<>(pendingActions));
    }

    public synchronized boolean enqueueAction(String idempotencyKey, String actionType,
                                              String targetCollection, String documentId, Object payload) {
        if (completedKeys.contains(idempotencyKey)) {
            return false;
        }
        for (OfflinePendingAction existing : pendingActions) {
            if (idempotencyKey.equals(existing.idempotencyKey)) {
                return false;
            }
        }
        OfflinePendingAction action = new OfflinePendingAction();
        action.actionId = "ACT-" + UUID.randomUUID().toString().substring(0, 8);
        action.idempotencyKey = idempotencyKey;
        action.actionType = actionType;
        action.targetCollection = targetCollection;
        action.documentId = documentId;
        action.payloadJson = gson.toJson(payload);
        action.createdAt = System.currentTimeMillis();
        action.retryCount = 0;
        action.status = Constants.SYNC_PENDING;
        pendingActions.add(action);
        persist();
        return true;
    }

    public synchronized void markActionSynced(String actionId) {
        Iterator<OfflinePendingAction> it = pendingActions.iterator();
        while (it.hasNext()) {
            OfflinePendingAction item = it.next();
            if (item.actionId.equals(actionId)) {
                if (item.idempotencyKey != null && !completedKeys.contains(item.idempotencyKey)) {
                    completedKeys.add(item.idempotencyKey);
                    if (completedKeys.size() > 200) {
                        completedKeys.remove(0);
                    }
                }
                it.remove();
                break;
            }
        }
        persist();
    }

    public synchronized void bufferLocation(LiveLocation location) {
        bufferedLocations.add(location);
        if (bufferedLocations.size() > 300) {
            bufferedLocations.remove(0);
        }
        persist();
    }

    public synchronized List<OfflinePendingAction> getPendingActionsSnapshot() {
        return new ArrayList<>(pendingActions);
    }

    public synchronized List<LiveLocation> drainBufferedLocations() {
        List<LiveLocation> copy = new ArrayList<>(bufferedLocations);
        bufferedLocations.clear();
        persist();
        return copy;
    }

    public synchronized void clearAll() {
        pendingActions.clear();
        bufferedLocations.clear();
        completedKeys.clear();
        persist();
    }

    public LiveData<Integer> getPendingCountLive() {
        return pendingCountLive;
    }

    public LiveData<List<OfflinePendingAction>> getPendingListLive() {
        return pendingListLive;
    }
}
