package com.voltops.driver.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.voltops.driver.R;
import com.voltops.driver.assignments.AssignmentsActivity;
import com.voltops.driver.battery.BatteryStatusActivity;
import com.voltops.driver.charging.SmartChargingActivity;
import com.voltops.driver.dashboard.HomeDashboardActivity;
import com.voltops.driver.profile.ProfileSettingsActivity;

public final class BottomNavHelper {
    private BottomNavHelper() {}

    public static void setup(Activity activity, BottomNavigationView nav, int selectedItemId) {
        nav.setOnItemSelectedListener(null);
        nav.setSelectedItemId(selectedItemId);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selectedItemId) {
                return true;
            }
            Intent intent = null;
            if (id == R.id.nav_home) {
                intent = new Intent(activity, HomeDashboardActivity.class);
            } else if (id == R.id.nav_assignments) {
                intent = new Intent(activity, AssignmentsActivity.class);
            } else if (id == R.id.nav_battery) {
                intent = new Intent(activity, BatteryStatusActivity.class);
            } else if (id == R.id.nav_charging) {
                intent = new Intent(activity, SmartChargingActivity.class);
            } else if (id == R.id.nav_profile) {
                intent = new Intent(activity, ProfileSettingsActivity.class);
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION);
                activity.startActivity(intent);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0);
                } else {
                    disableLegacyTransition(activity);
                }
                return true;
            }
            return false;
        });
    }

    @SuppressWarnings("deprecation")
    private static void disableLegacyTransition(Activity activity) {
        activity.overridePendingTransition(0, 0);
    }
}
