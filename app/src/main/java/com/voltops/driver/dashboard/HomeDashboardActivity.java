package com.voltops.driver.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.voltops.driver.R;
import com.voltops.driver.assignments.AssignmentsActivity;
import com.voltops.driver.battery.BatteryStatusActivity;
import com.voltops.driver.databinding.ActivityHomeDashboardBinding;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.notifications.NotificationsActivity;
import com.voltops.driver.routes.RouteDetailsActivity;
import com.voltops.driver.services.RouteTrackingService;
import com.voltops.driver.ui.BottomNavHelper;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;
import com.voltops.driver.utils.UiUtils;

public class HomeDashboardActivity extends AppCompatActivity {
    private ActivityHomeDashboardBinding binding;
    private DashboardViewModel viewModel;
    private boolean currentOnDuty = true;
    private String primaryAssignmentId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);
        viewModel.getRepository().startRealtimeListenersIfNeeded();

        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_home);
        observeData();
        restoreActiveRouteTrackingIfNeeded();

        binding.btnNotifications.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));

        binding.cardVehicle.setOnClickListener(v ->
                startActivity(new Intent(this, BatteryStatusActivity.class)));

        binding.btnQuickEvHealth.setOnClickListener(v ->
                startActivity(new Intent(this, BatteryStatusActivity.class)));

        View.OnClickListener openPrimaryRoute = v -> {
            if (primaryAssignmentId != null) {
                Intent i = new Intent(this, RouteDetailsActivity.class);
                i.putExtra(Constants.EXTRA_ASSIGNMENT_ID, primaryAssignmentId);
                startActivity(i);
            } else {
                startActivity(new Intent(this, AssignmentsActivity.class));
            }
        };

        binding.cardPrimaryAssignment.setOnClickListener(openPrimaryRoute);
        binding.btnViewAssignedRoute.setOnClickListener(openPrimaryRoute);
        binding.btnGoQuickRoute.setOnClickListener(openPrimaryRoute);

        binding.btnToggleDuty.setOnClickListener(v -> {
            boolean nextDuty = !currentOnDuty;
            viewModel.getRepository().setDutyStatus(nextDuty);
            if (!nextDuty) {
                RouteTrackingService.stop(this);
            }
            Toast.makeText(this, nextDuty ? "Shift active: ON DUTY" : "Shift paused: OFF DUTY", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_home);
    }

    private void observeData() {
        viewModel.getDriver().observe(this, user -> {
            if (user == null) return;
            binding.tvRiderName.setText(user.name);
            binding.tvAvatar.setText(user.avatarInitials != null ? user.avatarInitials : "DR");
            binding.tvDateShift.setText(FormatUtils.formatDateHeader(System.currentTimeMillis()) + " • " + user.shiftName);
            currentOnDuty = user.onDuty;
            binding.tvDutyPill.setText(user.onDuty ? "● ONLINE" : "● OFFLINE");
            binding.tvDutyPill.setTextColor(ContextCompat.getColor(this,
                    user.onDuty ? R.color.voltops_green : R.color.voltops_amber));
            binding.btnToggleDuty.setText(user.onDuty ? R.string.action_end_duty : R.string.action_start_duty);
        });

        viewModel.getVehicle().observe(this, vehicle -> {
            if (vehicle == null) return;
            binding.tvVehicleIdReg.setText(vehicle.vehicleId + " • " + vehicle.registrationNumber);
            binding.tvVehicleModel.setText(vehicle.model + (vehicle.isSimulatedTelemetry ? " (Simulated)" : ""));
            binding.tvVehicleStatus.setText(FormatUtils.formatStatusLabel(vehicle.status));
            binding.tvVehicleSoc.setText(vehicle.currentSOC + "%");
            int socColor = FormatUtils.getBatteryColor(this, vehicle.currentSOC);
            binding.tvVehicleSoc.setTextColor(socColor);
            binding.progressVehicleSoc.setProgress(vehicle.currentSOC);
            binding.progressVehicleSoc.setIndicatorColor(socColor);
            binding.tvVehicleRange.setText("Est. range " + FormatUtils.formatDistanceKm(vehicle.estimatedRangeKm));
        });

        viewModel.getStats().observe(this, stats -> {
            if (stats == null) return;
            binding.tvStatAssigned.setText(String.valueOf(stats.assignedDeliveries));
            binding.tvStatCompleted.setText(String.valueOf(stats.completedDeliveries));
            binding.tvStatPending.setText(String.valueOf(stats.pendingDeliveries));
            binding.tvStatDistance.setText(FormatUtils.formatDistanceKm(stats.totalDistanceKm));

            if (stats.unreadNotifications > 0) {
                binding.tvNotifBadge.setVisibility(View.VISIBLE);
                binding.tvNotifBadge.setText(String.valueOf(stats.unreadNotifications));
            } else {
                binding.tvNotifBadge.setVisibility(View.GONE);
            }

            Assignment featured = stats.activeAssignment != null ? stats.activeAssignment
                    : (stats.newAssignment != null ? stats.newAssignment : stats.upcomingAssignment);
            binding.homeMapPreview.setRouteData(featured, viewModel.getRepository().getLocationLive().getValue());

            if (featured != null) {
                primaryAssignmentId = featured.assignmentId;
                UiUtils.applyStatusPill(binding.tvPrimaryBadge, featured.status);
                binding.tvPrimaryAssignmentId.setText(featured.assignmentId);
                int stops = featured.orderedStops != null ? featured.orderedStops.size() : 0;
                binding.tvPrimarySummary.setText(stops + " stops • " + FormatUtils.formatDistanceKm(featured.totalDistanceKm)
                        + " • ETA " + FormatUtils.formatDurationMinutes(featured.estimatedDurationMinutes)
                        + "\nPickup: " + featured.pickupLocation);
                binding.tvUpcomingHint.setText(stats.upcomingAssignment != null && featured != stats.upcomingAssignment
                        ? "Queued next: " + stats.upcomingAssignment.assignmentId + " (" + stats.upcomingAssignment.orderedStops.size() + " stops)"
                        : "Tap to view optimized route & navigate");
                binding.btnGoQuickRoute.setText(Constants.ASSIGNMENT_IN_PROGRESS.equals(featured.status) ? "ROUTE" : "GO");
            } else {
                primaryAssignmentId = null;
                binding.tvPrimaryBadge.setText("STANDBY");
                binding.tvPrimaryAssignmentId.setText("No Active Assignments");
                binding.tvPrimarySummary.setText("Waiting for VoltOps dispatch assignment.");
                binding.tvUpcomingHint.setText("Tap to review route history");
                binding.btnGoQuickRoute.setText("ROUTES");
            }
        });

        viewModel.getRepository().getLocationLive().observe(this, loc ->
                binding.homeMapPreview.setRouteData(viewModel.getRepository().getPrimaryOrActiveAssignment(), loc));

        viewModel.getOnlineState().observe(this, online -> updateSyncBanner());
        viewModel.getPendingSyncCount().observe(this, count -> updateSyncBanner());
    }

    private void updateSyncBanner() {
        Boolean online = viewModel.getOnlineState().getValue();
        Integer pending = viewModel.getPendingSyncCount().getValue();
        int p = pending != null ? pending : 0;
        boolean isOnline = online == null || online;
        boolean fb = viewModel.getRepository().isLiveFirebaseSession();

        if (!isOnline) {
            binding.tvSyncBanner.setText(getString(R.string.mode_offline) + " (" + p + " pending)");
            binding.tvSyncBanner.setTextColor(ContextCompat.getColor(this, R.color.voltops_amber));
        } else if (p > 0) {
            binding.tvSyncBanner.setText("Syncing " + p + " queued updates...");
            binding.tvSyncBanner.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        } else if (fb) {
            binding.tvSyncBanner.setText("Live Sync • evseva-3f25f");
            binding.tvSyncBanner.setTextColor(ContextCompat.getColor(this, R.color.voltops_green));
        } else {
            binding.tvSyncBanner.setText(getString(R.string.mode_local_demo));
            binding.tvSyncBanner.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void restoreActiveRouteTrackingIfNeeded() {
        String activeId = viewModel.getRepository().getSessionManager().getActiveRouteId();
        if (activeId != null) {
            Assignment a = viewModel.getRepository().getAssignmentById(activeId);
            if (a != null && Constants.ASSIGNMENT_IN_PROGRESS.equals(a.status)) {
                RouteTrackingService.start(this, activeId);
            }
        }
    }
}
