package com.voltops.driver.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class NetworkMonitor {
    private final MutableLiveData<Boolean> isOnline = new MutableLiveData<>(true);
    private final ConnectivityManager connectivityManager;

    public NetworkMonitor(Context context) {
        connectivityManager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        updateCurrentState();
        if (connectivityManager != null) {
            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            try {
                connectivityManager.registerNetworkCallback(request, new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        isOnline.postValue(true);
                    }

                    @Override
                    public void onLost(@NonNull Network network) {
                        updateCurrentState();
                    }
                });
            } catch (SecurityException ignored) {
                isOnline.postValue(true);
            }
        }
    }

    private void updateCurrentState() {
        if (connectivityManager == null) {
            isOnline.postValue(false);
            return;
        }
        Network active = connectivityManager.getActiveNetwork();
        if (active == null) {
            isOnline.postValue(false);
            return;
        }
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(active);
        boolean connected = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        isOnline.postValue(connected);
    }

    public boolean isCurrentlyOnline() {
        Boolean val = isOnline.getValue();
        return val == null || val;
    }

    public LiveData<Boolean> getOnlineLiveData() {
        return isOnline;
    }
}
