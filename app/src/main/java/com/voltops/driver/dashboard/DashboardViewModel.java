package com.voltops.driver.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.models.AppNotification;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.User;
import com.voltops.driver.models.Vehicle;
import com.voltops.driver.utils.Constants;

import java.util.List;

public class DashboardViewModel extends AndroidViewModel {
    public static class DashboardStats {
        public int assignedDeliveries;
        public int completedDeliveries;
        public int pendingDeliveries;
        public double totalDistanceKm;
        public Assignment newAssignment;
        public Assignment activeAssignment;
        public Assignment upcomingAssignment;
        public int unreadNotifications;
    }

    private final DriverRepository repository;
    private final MediatorLiveData<DashboardStats> statsLive = new MediatorLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        repository = ((VoltOpsApplication) application).getRepository();
        statsLive.addSource(repository.getAssignmentsLive(), list -> recompute());
        statsLive.addSource(repository.getNotificationsLive(), list -> recompute());
        recompute();
    }

    private void recompute() {
        List<Assignment> assignments = repository.getAssignmentsLive().getValue();
        List<AppNotification> notifs = repository.getNotificationsLive().getValue();
        DashboardStats stats = new DashboardStats();

        if (assignments != null) {
            for (Assignment a : assignments) {
                if (Constants.ASSIGNMENT_CANCELLED.equals(a.status) || Constants.ASSIGNMENT_REJECTED.equals(a.status)) {
                    continue;
                }
                if (a.orderedStops != null) {
                    stats.assignedDeliveries += a.orderedStops.size();
                    for (DeliveryStop stop : a.orderedStops) {
                        if (Constants.DELIVERY_DELIVERED.equals(stop.status)) {
                            stats.completedDeliveries++;
                        } else if (!Constants.DELIVERY_FAILED.equals(stop.status)) {
                            stats.pendingDeliveries++;
                        }
                    }
                }
                if (Constants.ASSIGNMENT_COMPLETED.equals(a.status) || Constants.ASSIGNMENT_IN_PROGRESS.equals(a.status)) {
                    stats.totalDistanceKm += a.totalDistanceKm;
                }
                if (Constants.ASSIGNMENT_NEW.equals(a.status) && stats.newAssignment == null) {
                    stats.newAssignment = a;
                } else if (Constants.ASSIGNMENT_IN_PROGRESS.equals(a.status) && stats.activeAssignment == null) {
                    stats.activeAssignment = a;
                } else if (Constants.ASSIGNMENT_ACCEPTED.equals(a.status) && stats.upcomingAssignment == null) {
                    stats.upcomingAssignment = a;
                }
            }
        }

        if (notifs != null) {
            for (AppNotification n : notifs) {
                if (!n.read) stats.unreadNotifications++;
            }
        }
        statsLive.setValue(stats);
    }

    public DriverRepository getRepository() {
        return repository;
    }

    public LiveData<User> getDriver() { return repository.getDriverLive(); }
    public LiveData<Vehicle> getVehicle() { return repository.getVehicleLive(); }
    public LiveData<DashboardStats> getStats() { return statsLive; }
    public LiveData<Boolean> getOnlineState() { return repository.getNetworkMonitor().getOnlineLiveData(); }
    public LiveData<Integer> getPendingSyncCount() { return repository.getSyncQueue().getPendingCountLive(); }
}
