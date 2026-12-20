package com.voltops.driver.firebase;

import android.content.Context;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.PersistentCacheSettings;
import com.google.firebase.storage.FirebaseStorage;
import com.voltops.driver.BuildConfig;

public class FirebaseRuntime {
    private static final String TAG = "VoltOpsFirebase";
    private static final String RTDB_FALLBACK_URL = "https://evseva-3f25f-default-rtdb.firebaseio.com";

    private final boolean firebaseEnabled;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private FirebaseDatabase realtimeDb;
    private FirebaseStorage storage;

    public FirebaseRuntime(Context context) {
        boolean configured = false;
        if (BuildConfig.HAS_GOOGLE_SERVICES) {
            try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(context);
                }
                if (!FirebaseApp.getApps(context).isEmpty()) {
                    auth = FirebaseAuth.getInstance();
                    firestore = FirebaseFirestore.getInstance();
                    try {
                        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                                .build();
                        firestore.setFirestoreSettings(settings);
                    } catch (Exception e) {
                        Log.w(TAG, "Firestore settings already initialized: " + e.getMessage());
                    }

                    try {
                        realtimeDb = FirebaseDatabase.getInstance();
                    } catch (Exception e) {
                        realtimeDb = FirebaseDatabase.getInstance(RTDB_FALLBACK_URL);
                    }
                    try {
                        realtimeDb.setPersistenceEnabled(true);
                    } catch (Exception e) {
                        Log.w(TAG, "RTDB persistence skipped: " + e.getMessage());
                    }

                    storage = FirebaseStorage.getInstance();

                    try {
                        FirebaseAppCheck appCheck = FirebaseAppCheck.getInstance();
                        if (BuildConfig.DEBUG) {
                            appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
                        } else {
                            appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance());
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "AppCheck init skipped: " + e.getMessage());
                    }

                    configured = true;
                }
            } catch (Exception e) {
                Log.w(TAG, "Firebase initialization skipped; running in Local Demo Mode: " + e.getMessage());
                configured = false;
            }
        }
        this.firebaseEnabled = configured;
    }

    public boolean isFirebaseEnabled() {
        return firebaseEnabled;
    }

    public FirebaseAuth getAuth() {
        return auth;
    }

    public FirebaseFirestore getFirestore() {
        return firestore;
    }

    public FirebaseDatabase getRealtimeDb() {
        return realtimeDb;
    }

    public FirebaseStorage getStorage() {
        return storage;
    }
}
