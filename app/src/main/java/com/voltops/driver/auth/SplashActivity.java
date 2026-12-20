package com.voltops.driver.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.dashboard.HomeDashboardActivity;
import com.voltops.driver.databinding.ActivitySplashBinding;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        DriverRepository repo = ((VoltOpsApplication) getApplication()).getRepository();
        binding.tvSplashMode.setText(repo.isFirebaseConnected()
                ? getString(R.string.mode_firebase_live)
                : getString(R.string.mode_local_demo));

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Class<?> target = repo.isAuthenticated()
                    ? HomeDashboardActivity.class
                    : LoginActivity.class;
            startActivity(new Intent(SplashActivity.this, target));
            finish();
        }, 900);
    }
}
