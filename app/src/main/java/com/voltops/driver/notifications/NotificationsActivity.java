package com.voltops.driver.notifications;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.adapters.NotificationAdapter;
import com.voltops.driver.battery.BatteryStatusActivity;
import com.voltops.driver.charging.SmartChargingActivity;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityNotificationsBinding;
import com.voltops.driver.deliveries.DeliveryDetailsActivity;
import com.voltops.driver.routes.RouteDetailsActivity;
import com.voltops.driver.utils.Constants;

public class NotificationsActivity extends AppCompatActivity {
    private ActivityNotificationsBinding binding;
    private DriverRepository repository;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new NotificationAdapter(n -> {
            repository.markNotificationRead(n.notificationId);
            if (n.deliveryId != null && !n.deliveryId.isEmpty()) {
                Intent i = new Intent(this, DeliveryDetailsActivity.class);
                i.putExtra(Constants.EXTRA_DELIVERY_ID, n.deliveryId);
                startActivity(i);
            } else if (n.assignmentId != null && !n.assignmentId.isEmpty()) {
                Intent i = new Intent(this, RouteDetailsActivity.class);
                i.putExtra(Constants.EXTRA_ASSIGNMENT_ID, n.assignmentId);
                startActivity(i);
            } else if (Constants.NOTIF_CHARGING.equals(n.type)) {
                startActivity(new Intent(this, SmartChargingActivity.class));
            } else if (Constants.NOTIF_BATTERY.equals(n.type)) {
                startActivity(new Intent(this, BatteryStatusActivity.class));
            }
        });

        binding.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        binding.rvNotifications.setAdapter(adapter);

        repository.getNotificationsLive().observe(this, list -> {
            adapter.submitList(list);
            binding.tvEmptyNotif.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}
