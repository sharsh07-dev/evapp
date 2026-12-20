package com.voltops.driver.charging;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivitySmartChargingBinding;
import com.voltops.driver.models.ChargingAssignment;
import com.voltops.driver.ui.BottomNavHelper;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;
import com.voltops.driver.utils.NavigationHelper;
import com.voltops.driver.utils.UiUtils;

public class SmartChargingActivity extends AppCompatActivity {
    private ActivitySmartChargingBinding binding;
    private DriverRepository repository;
    private ChargingAssignment currentCharging;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySmartChargingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_charging);

        binding.btnNavigateCharger.setOnClickListener(v -> {
            if (currentCharging != null) {
                NavigationHelper.openTurnByTurnNavigation(this,
                        currentCharging.latitude, currentCharging.longitude, currentCharging.stationName);
            }
        });

        binding.btnStartChargingSession.setOnClickListener(v -> {
            String nextState = currentCharging != null && Constants.CHARGING_CHARGING.equals(currentCharging.status)
                    ? Constants.CHARGING_COMPLETED
                    : Constants.CHARGING_CHARGING;
            repository.updateChargingStatus(nextState, null,
                    (ok, msg) -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show());
        });

        binding.btnReportChargerUnavailable.setOnClickListener(v ->
                confirmIssue(Constants.CHARGING_UNAVAILABLE, "Charger Unavailable",
                        "Notify VoltOps dispatcher that this charger bay is occupied or offline so a backup station is assigned?"));

        binding.btnReportChargingFailure.setOnClickListener(v ->
                confirmIssue(Constants.CHARGING_FAILED, "Charging Failure",
                        "Report a connector/session failure to the VoltOps fleet control center?"));

        repository.getChargingLive().observe(this, this::render);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_charging);
    }

    private void render(ChargingAssignment chg) {
        currentCharging = chg;
        if (chg == null) {
            binding.tvStationName.setText("No Charging Slot Scheduled");
            return;
        }
        binding.tvStationName.setText(chg.stationName);
        binding.tvStationAddress.setText(chg.stationAddress);
        UiUtils.applyStatusPill(binding.tvChargingStatusBadge, chg.status);

        binding.tvChargerDetails.setText("Charger ID: " + chg.chargerId + "\nAvailability: " + chg.chargerAvailability);
        binding.tvChargingWindow.setText("Recommended Slot: " + chg.scheduledStartTime + " – " + chg.scheduledEndTime
                + "  (" + chg.estimatedDurationMinutes + " min)");
        binding.tvTargetSoc.setText("Target SOC: " + chg.targetSOC + "%");

        binding.btnStartChargingSession.setText(Constants.CHARGING_CHARGING.equals(chg.status)
                ? "Mark Session: Charging Completed"
                : "Mark Session: Charging Started");
    }

    private void confirmIssue(String status, String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Send Alert", (d, w) ->
                        repository.updateChargingStatus(status, title, (ok, msg) ->
                                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
