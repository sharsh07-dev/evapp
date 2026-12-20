package com.voltops.driver.utils;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.voltops.driver.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class FormatUtils {
    private FormatUtils() {}

    public static String formatDateHeader(long millis) {
        return new SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatTime(long millis) {
        if (millis <= 0) return "--";
        return new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatRelativeTime(long millis) {
        if (millis <= 0) return "--";
        long diff = System.currentTimeMillis() - millis;
        if (diff < 60_000L) return "Just now";
        if (diff < 3_600_000L) return (diff / 60_000L) + "m ago";
        if (diff < 86_400_000L) return (diff / 3_600_000L) + "h ago";
        return formatDateHeader(millis);
    }

    public static String formatDistanceKm(double km) {
        return String.format(Locale.getDefault(), "%.1f km", km);
    }

    public static String formatDurationMinutes(int minutes) {
        if (minutes < 60) {
            return minutes + " min";
        }
        int hrs = minutes / 60;
        int rem = minutes % 60;
        return rem == 0 ? hrs + "h" : hrs + "h " + rem + "m";
    }

    public static String formatStatusLabel(String rawStatus) {
        if (rawStatus == null || rawStatus.trim().isEmpty()) return "Unknown";
        switch (rawStatus) {
            case Constants.ASSIGNMENT_NEW: return "New";
            case Constants.ASSIGNMENT_ACCEPTED: return "Accepted";
            case Constants.ASSIGNMENT_IN_PROGRESS: return "In Progress";
            case Constants.ASSIGNMENT_COMPLETED: return "Completed";
            case Constants.ASSIGNMENT_REJECTED: return "Rejected";
            case Constants.ASSIGNMENT_CANCELLED: return "Cancelled";
            case Constants.DELIVERY_PENDING: return "Pending";
            case Constants.DELIVERY_ARRIVED: return "Arrived";
            case Constants.DELIVERY_DELIVERED: return "Delivered";
            case Constants.DELIVERY_FAILED: return "Failed";
            case Constants.CHARGING_ASSIGNED: return "Scheduled";
            case Constants.CHARGING_EN_ROUTE: return "En Route";
            case Constants.CHARGING_CHARGING: return "Charging";
            case Constants.CHARGING_UNAVAILABLE: return "Unavailable";
            case Constants.CHARGING_FAILED: return "Failed";
            case "AVAILABLE_CHARGING_RECOMMENDED": return "Charge Suggested";
            case "ON_ROUTE": return "On Route";
            case "NOT_CHARGING": return "Standby";
            default:
                String[] parts = rawStatus.toLowerCase(Locale.ROOT).split("_");
                StringBuilder sb = new StringBuilder();
                for (String p : parts) {
                    if (p.isEmpty()) continue;
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
                }
                return sb.toString();
        }
    }

    public static int getStatusColor(Context context, String status) {
        if (status == null) {
            return ContextCompat.getColor(context, R.color.text_secondary);
        }
        switch (status) {
            case Constants.ASSIGNMENT_NEW:
            case Constants.CHARGING_ASSIGNED:
                return ContextCompat.getColor(context, R.color.voltops_amber);
            case Constants.ASSIGNMENT_ACCEPTED:
            case Constants.ASSIGNMENT_IN_PROGRESS:
            case Constants.DELIVERY_ARRIVED:
            case Constants.CHARGING_EN_ROUTE:
            case Constants.CHARGING_CHARGING:
                return ContextCompat.getColor(context, R.color.voltops_black);
            case Constants.ASSIGNMENT_COMPLETED:
            case Constants.DELIVERY_DELIVERED:
                return ContextCompat.getColor(context, R.color.voltops_green);
            case Constants.ASSIGNMENT_REJECTED:
            case Constants.ASSIGNMENT_CANCELLED:
            case Constants.DELIVERY_FAILED:
            case Constants.CHARGING_UNAVAILABLE:
            case Constants.CHARGING_FAILED:
                return ContextCompat.getColor(context, R.color.status_danger);
            default:
                return ContextCompat.getColor(context, R.color.voltops_amber);
        }
    }

    public static int getBatteryColor(Context context, int socPercent) {
        if (socPercent <= 20) {
            return ContextCompat.getColor(context, R.color.status_danger);
        } else if (socPercent <= 40) {
            return ContextCompat.getColor(context, R.color.voltops_amber);
        }
        return ContextCompat.getColor(context, R.color.voltops_green);
    }
}
