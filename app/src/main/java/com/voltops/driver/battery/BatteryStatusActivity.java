package com.voltops.driver.battery;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.charging.SmartChargingActivity;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityBatteryStatusBinding;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.Vehicle;
import com.voltops.driver.ui.BottomNavHelper;
import com.voltops.driver.utils.BatteryCalculator;
import com.voltops.driver.utils.FormatUtils;

import java.util.Locale;

public class BatteryStatusActivity extends AppCompatActivity {
    private ActivityBatteryStatusBinding binding;
    private DriverRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBatteryStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_battery);

        binding.btnBackBattery.setOnClickListener(v -> finish());
        binding.btnMoreBattery.setOnClickListener(v ->
                startActivity(new Intent(this, SmartChargingActivity.class)));

        binding.btnWireframeRescan.setOnClickListener(v -> {
            render();
            Toast.makeText(this, "EV diagnostics rescanned.", Toast.LENGTH_SHORT).show();
        });
        binding.btnWireframeCycle.setOnClickListener(v -> binding.evWireframeView.cycleNode());
        binding.btnWireframeMore.setOnClickListener(v ->
                startActivity(new Intent(this, SmartChargingActivity.class)));

        binding.btnOpenSmartCharging.setOnClickListener(v ->
                startActivity(new Intent(this, SmartChargingActivity.class)));

        binding.btnNotifyFleetLowBattery.setOnClickListener(v -> {
            Vehicle vehicle = repository.getVehicleLive().getValue();
            Assignment active = repository.getPrimaryOrActiveAssignment();
            String msg = vehicle != null
                    ? "Driver reported low battery / range concern on " + vehicle.vehicleId + " (" + vehicle.currentSOC + "% SOC)."
                    : "Driver reported battery warning.";
            repository.reportOperationalIssue("BATTERY_WARNING",
                    active != null ? active.assignmentId : null,
                    null, "Low battery / range warning", msg,
                    (ok, res) -> Toast.makeText(this, res, Toast.LENGTH_LONG).show());
        });

        repository.getVehicleLive().observe(this, v -> render());
        repository.getAssignmentsLive().observe(this, list -> render());
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_battery);
    }

    private void render() {
        Vehicle vehicle = repository.getVehicleLive().getValue();
        if (vehicle == null) return;
        Assignment active = repository.getPrimaryOrActiveAssignment();

        binding.tvBatteryVehicle.setText("EV Telemetry (" + vehicle.vehicleId + ")");
        binding.tvTelemetrySource.setText((vehicle.isSimulatedTelemetry ? "Simulated • " : "Live • ")
                + "Today, " + FormatUtils.formatTime(System.currentTimeMillis()));

        binding.tvBatterySocBig.setText(vehicle.currentSOC + "%");
        int color = FormatUtils.getBatteryColor(this, vehicle.currentSOC);
        binding.progressBattery.setProgress(vehicle.currentSOC);
        binding.progressBattery.setIndicatorColor(color);

        binding.evWireframeView.setTelemetry(vehicle.currentSOC, vehicle.estimatedRangeKm, vehicle.batteryHealthPercent);

        binding.tvRangeHealth.setText("Est. " + FormatUtils.formatDistanceKm(vehicle.estimatedRangeKm)
                + " • SOH " + vehicle.batteryHealthPercent + "% • "
                + String.format(Locale.getDefault(), "%.1f°C • %.0fV", vehicle.batteryTemperature, vehicle.batteryVoltage));
        binding.tvChargingState.setText("Charging: " + FormatUtils.formatStatusLabel(vehicle.chargingStatus)
                + " • Tire " + vehicle.tireHealthPercent + "%");
        binding.tvVehicleCoords.setText(String.format(Locale.getDefault(),
                "GPS %.4f, %.4f • %s • Alert: %s",
                vehicle.latitude, vehicle.longitude, FormatUtils.formatStatusLabel(vehicle.status),
                vehicle.maintenanceAlert != null ? vehicle.maintenanceAlert : "None"));

        BatteryCalculator.EnergyAssessment eval = BatteryCalculator.evaluate(vehicle, active);
        binding.tvPredictedArrivalSoc.setText("Predicted Arrival: " + eval.predictedArrivalSoc + "% SOC");
        binding.tvRemainingRouteMetrics.setText(String.format(Locale.getDefault(),
                "Remaining %.1f km • Need %.1f kWh", eval.remainingDistanceKm, eval.requiredEnergyKwh));
        binding.tvRecommendedAction.setText("Authorized Action: " + eval.recommendation);
        binding.dotRouteEnergy.setBackgroundResource(eval.insufficientForRoute || eval.predictedArrivalSoc < 35
                ? R.drawable.dot_amber : R.drawable.dot_green);

        if (eval.insufficientForRoute) {
            binding.cardLowBatteryWarning.setVisibility(View.VISIBLE);
            binding.tvLowBatteryMessage.setText(eval.recommendation);
        } else {
            binding.cardLowBatteryWarning.setVisibility(View.GONE);
        }
    }
}
