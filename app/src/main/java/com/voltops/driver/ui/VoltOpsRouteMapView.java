package com.voltops.driver.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.voltops.driver.R;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.LiveLocation;
import com.voltops.driver.utils.Constants;

import java.util.ArrayList;
import java.util.List;

public class VoltOpsRouteMapView extends View {
    private final Paint roadMajorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint roadMinorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routeLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint depotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stopPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint driverPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint driverHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float density = 1f;
    private Assignment assignment;
    private LiveLocation driverLocation;

    public VoltOpsRouteMapView(Context context) {
        super(context);
        init(context);
    }

    public VoltOpsRouteMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public VoltOpsRouteMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private float dp(float v) {
        return v * density;
    }

    private void init(Context context) {
        density = context.getResources().getDisplayMetrics().density;

        roadMinorPaint.setColor(ContextCompat.getColor(context, R.color.map_grid));
        roadMinorPaint.setStrokeWidth(dp(1f));

        roadMajorPaint.setColor(ContextCompat.getColor(context, R.color.map_road));
        roadMajorPaint.setStrokeWidth(dp(6f));

        routeLinePaint.setColor(ContextCompat.getColor(context, R.color.voltops_black));
        routeLinePaint.setStyle(Paint.Style.STROKE);
        routeLinePaint.setStrokeCap(Paint.Cap.ROUND);
        routeLinePaint.setStrokeJoin(Paint.Join.ROUND);
        routeLinePaint.setStrokeWidth(dp(3.5f));

        depotPaint.setColor(ContextCompat.getColor(context, R.color.voltops_black));

        markerRingPaint.setColor(ContextCompat.getColor(context, R.color.voltops_surface));
        markerRingPaint.setStyle(Paint.Style.FILL);

        stopPaint.setStyle(Paint.Style.FILL);

        driverPaint.setColor(ContextCompat.getColor(context, R.color.voltops_black));
        driverHaloPaint.setColor(ContextCompat.getColor(context, R.color.voltops_green));
        driverHaloPaint.setAlpha(70);

        labelBgPaint.setColor(0xEEFFFFFF);
        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        labelPaint.setTextSize(dp(11f));
        labelPaint.setFakeBoldText(true);

        numberPaint.setColor(ContextCompat.getColor(context, R.color.text_on_accent));
        numberPaint.setTextSize(dp(11f));
        numberPaint.setFakeBoldText(true);
        numberPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setRouteData(Assignment assignment, LiveLocation driverLocation) {
        this.assignment = assignment;
        this.driverLocation = driverLocation;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        canvas.drawColor(ContextCompat.getColor(getContext(), R.color.map_land));

        // Clean Uber-style street grid
        float step = dp(38f);
        for (float x = step; x < w; x += step) {
            canvas.drawLine(x, 0, x, h, roadMinorPaint);
        }
        for (float y = step; y < h; y += step) {
            canvas.drawLine(0, y, w, y, roadMinorPaint);
        }
        canvas.drawLine(0, h * 0.36f, w, h * 0.44f, roadMajorPaint);
        canvas.drawLine(w * 0.28f, 0, w * 0.36f, h, roadMajorPaint);
        canvas.drawLine(w * 0.68f, 0, w * 0.62f, h, roadMajorPaint);

        if (assignment == null || assignment.orderedStops == null || assignment.orderedStops.isEmpty()) {
            canvas.drawText("Ready for dispatch", dp(20f), h / 2f, labelPaint);
            return;
        }

        List<double[]> coords = new ArrayList<>();
        coords.add(new double[]{assignment.depotLatitude, assignment.depotLongitude});
        for (DeliveryStop s : assignment.orderedStops) {
            coords.add(new double[]{s.latitude, s.longitude});
        }
        if (driverLocation != null && driverLocation.latitude != 0) {
            coords.add(new double[]{driverLocation.latitude, driverLocation.longitude});
        }

        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        for (double[] c : coords) {
            minLat = Math.min(minLat, c[0]);
            maxLat = Math.max(maxLat, c[0]);
            minLng = Math.min(minLng, c[1]);
            maxLng = Math.max(maxLng, c[1]);
        }
        double latSpan = Math.max(0.01, maxLat - minLat);
        double lngSpan = Math.max(0.01, maxLng - minLng);

        float padX = dp(42f);
        float padTop = dp(56f);
        float padBottom = dp(56f);
        float drawW = Math.max(dp(80f), w - padX * 2f);
        float drawH = Math.max(dp(80f), h - padTop - padBottom);

        Path routePath = new Path();
        float depotX = (float) (padX + ((assignment.depotLongitude - minLng) / lngSpan) * drawW);
        float depotY = (float) (h - padBottom - ((assignment.depotLatitude - minLat) / latSpan) * drawH);
        routePath.moveTo(depotX, depotY);

        for (DeliveryStop stop : assignment.orderedStops) {
            float sx = (float) (padX + ((stop.longitude - minLng) / lngSpan) * drawW);
            float sy = (float) (h - padBottom - ((stop.latitude - minLat) / latSpan) * drawH);
            routePath.lineTo(sx, sy);
        }
        canvas.drawPath(routePath, routeLinePaint);

        // Depot square marker + pill tag
        float halfSq = dp(7f);
        canvas.drawRoundRect(new RectF(depotX - halfSq - dp(2f), depotY - halfSq - dp(2f),
                depotX + halfSq + dp(2f), depotY + halfSq + dp(2f)), dp(4f), dp(4f), markerRingPaint);
        canvas.drawRoundRect(new RectF(depotX - halfSq, depotY - halfSq, depotX + halfSq, depotY + halfSq),
                dp(3f), dp(3f), depotPaint);

        float pillW = dp(34f);
        float pillH = dp(18f);
        float pillX = Math.min(w - pillW - dp(8f), depotX + dp(12f));
        float pillY = depotY - pillH / 2f;
        canvas.drawRoundRect(new RectF(pillX, pillY, pillX + pillW, pillY + pillH), dp(9f), dp(9f), labelBgPaint);
        canvas.drawText("HUB", pillX + dp(6f), pillY + dp(13f), labelPaint);

        // Stops with crisp white border ring
        float stopRadius = dp(11f);
        for (DeliveryStop stop : assignment.orderedStops) {
            float sx = (float) (padX + ((stop.longitude - minLng) / lngSpan) * drawW);
            float sy = (float) (h - padBottom - ((stop.latitude - minLat) / latSpan) * drawH);

            if (Constants.DELIVERY_DELIVERED.equals(stop.status)) {
                stopPaint.setColor(ContextCompat.getColor(getContext(), R.color.voltops_green));
            } else if (Constants.DELIVERY_FAILED.equals(stop.status)) {
                stopPaint.setColor(ContextCompat.getColor(getContext(), R.color.status_danger));
            } else if (Constants.DELIVERY_ARRIVED.equals(stop.status)) {
                stopPaint.setColor(ContextCompat.getColor(getContext(), R.color.voltops_black));
            } else {
                stopPaint.setColor(ContextCompat.getColor(getContext(), R.color.voltops_amber));
            }
            canvas.drawCircle(sx, sy, stopRadius + dp(2f), markerRingPaint);
            canvas.drawCircle(sx, sy, stopRadius, stopPaint);
            canvas.drawText(String.valueOf(stop.stopOrder), sx, sy + dp(4f), numberPaint);
        }

        // Driver EV marker
        if (driverLocation != null && driverLocation.latitude != 0) {
            float dx = (float) (padX + ((driverLocation.longitude - minLng) / lngSpan) * drawW);
            float dy = (float) (h - padBottom - ((driverLocation.latitude - minLat) / latSpan) * drawH);
            canvas.drawCircle(dx, dy, dp(18f), driverHaloPaint);
            canvas.drawCircle(dx, dy, dp(9.5f), markerRingPaint);
            canvas.drawCircle(dx, dy, dp(7.5f), driverPaint);
        }
    }
}
