package com.voltops.driver.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public final class NavigationHelper {
    private NavigationHelper() {}

    public static void openTurnByTurnNavigation(Context context, double lat, double lng, String label) {
        Uri gmmUri = Uri.parse("google.navigation:q=" + lat + "," + lng + "&mode=d");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        try {
            if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
                context.startActivity(mapIntent);
                return;
            }
        } catch (Exception ignored) {}

        Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + lat + "," + lng + "&travelmode=driving");
        Intent browserIntent = new Intent(Intent.ACTION_VIEW, webUri);
        try {
            context.startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(context, "No maps or browser app found for " + label, Toast.LENGTH_SHORT).show();
        }
    }

    public static void dialPhone(Context context, String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) return;
        try {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phoneNumber.trim()));
            context.startActivity(dial);
        } catch (Exception e) {
            Toast.makeText(context, "No phone dialer available.", Toast.LENGTH_SHORT).show();
        }
    }
}
