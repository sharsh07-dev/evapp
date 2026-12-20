package com.voltops.driver.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.auth.LoginActivity;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityProfileSettingsBinding;
import com.voltops.driver.services.RouteTrackingService;
import com.voltops.driver.ui.BottomNavHelper;
import com.voltops.driver.utils.SessionManager;

public class ProfileSettingsActivity extends AppCompatActivity {
    private ActivityProfileSettingsBinding binding;
    private DriverRepository repository;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        session = repository.getSessionManager();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_profile);

        binding.switchNotifAssignments.setChecked(session.isAssignmentNotifEnabled());
        binding.switchNotifBattery.setChecked(session.isBatteryNotifEnabled());
        binding.switchNotifTraffic.setChecked(session.isTrafficNotifEnabled());

        binding.switchNotifAssignments.setOnCheckedChangeListener((btn, checked) -> session.setAssignmentNotifEnabled(checked));
        binding.switchNotifBattery.setOnCheckedChangeListener((btn, checked) -> session.setBatteryNotifEnabled(checked));
        binding.switchNotifTraffic.setOnCheckedChangeListener((btn, checked) -> session.setTrafficNotifEnabled(checked));

        long currentInterval = session.getGpsIntervalMs();
        if (currentInterval >= 25_000L) {
            binding.chipGps30s.setChecked(true);
        } else if (currentInterval >= 12_000L) {
            binding.chipGps15s.setChecked(true);
        } else {
            binding.chipGps5s.setChecked(true);
        }
        binding.chipGroupGpsInterval.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int id = group.getCheckedChipId();
            if (id == R.id.chipGps30s) {
                session.setGpsIntervalMs(30_000L);
            } else if (id == R.id.chipGps15s) {
                session.setGpsIntervalMs(15_000L);
            } else {
                session.setGpsIntervalMs(5_000L);
            }
        });

        binding.btnResetDemo.setVisibility(repository.isLiveFirebaseSession() ? View.GONE : View.VISIBLE);
        binding.btnResetDemo.setOnClickListener(v -> {
            RouteTrackingService.stop(this);
            repository.resetDemoScenario();
            Toast.makeText(this, "Demo scenario reset to initial state.", Toast.LENGTH_SHORT).show();
        });

        binding.btnFlushSync.setOnClickListener(v -> {
            repository.flushOfflineQueue();
            Toast.makeText(this, "Offline queue synchronization triggered.", Toast.LENGTH_SHORT).show();
        });

        binding.btnLogout.setOnClickListener(v -> {
            RouteTrackingService.stop(this);
            repository.logout();
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });

        repository.getDriverLive().observe(this, user -> {
            if (user == null) return;
            binding.tvProfileAvatar.setText(user.avatarInitials != null ? user.avatarInitials : "DR");
            binding.tvProfileName.setText(user.name);
            binding.tvProfileEmployeeId.setText("ID: " + user.employeeId + "  •  " + user.role);
            binding.tvProfileDetails.setText("Phone: " + user.phone
                    + "\nEmail: " + user.email
                    + "\nDepot: " + user.depotName
                    + "\nVehicle: " + user.assignedVehicleId
                    + "\nShift: " + user.shiftName);
        });

        repository.getSyncQueue().getPendingCountLive().observe(this, count -> {
            int c = count != null ? count : 0;
            String mode = repository.isLiveFirebaseSession()
                    ? "Firebase Live (evseva-3f25f)"
                    : "Offline Demo Preview";
            binding.tvSyncQueueInfo.setText("Backend: " + mode + "\nPending queued updates: " + c);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_profile);
    }
}
