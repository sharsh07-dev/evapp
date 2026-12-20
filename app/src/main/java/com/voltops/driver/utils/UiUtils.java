package com.voltops.driver.utils;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.voltops.driver.R;

public final class UiUtils {
    private UiUtils() {}

    public static float dp(Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }

    public static void applyTopStatusBarPadding(View target) {
        if (target == null) return;
        final int origTop = target.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(target, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), origTop + sys.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
    }

    public static void applyStatusPill(TextView badge, String rawStatus) {
        if (badge == null) return;
        Context ctx = badge.getContext();
        badge.setText(FormatUtils.formatStatusLabel(rawStatus));

        if (rawStatus == null) {
            badge.setBackgroundResource(R.drawable.bg_pill_status);
            badge.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            return;
        }

        switch (rawStatus) {
            case Constants.ASSIGNMENT_COMPLETED:
            case Constants.DELIVERY_DELIVERED:
            case Constants.CHARGING_CHARGING:
            case Constants.ASSIGNMENT_IN_PROGRESS:
            case Constants.ASSIGNMENT_ACCEPTED:
            case Constants.DELIVERY_ARRIVED:
                badge.setBackgroundResource(R.drawable.bg_pill_green);
                badge.setTextColor(ContextCompat.getColor(ctx, R.color.voltops_green));
                break;
            case Constants.ASSIGNMENT_REJECTED:
            case Constants.ASSIGNMENT_CANCELLED:
            case Constants.DELIVERY_FAILED:
            case Constants.CHARGING_UNAVAILABLE:
            case Constants.CHARGING_FAILED:
                badge.setBackgroundResource(R.drawable.bg_pill_red);
                badge.setTextColor(ContextCompat.getColor(ctx, R.color.status_danger));
                break;
            default:
                badge.setBackgroundResource(R.drawable.bg_pill_amber);
                badge.setTextColor(ContextCompat.getColor(ctx, R.color.voltops_amber));
                break;
        }
    }
}
