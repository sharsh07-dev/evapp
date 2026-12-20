package com.voltops.driver.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.voltops.driver.R;

import java.util.Locale;

public class VoltOpsEvWireframeView extends View {
    private final Paint chassisStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerWirePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint batteryWirePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hotspotHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hotspotDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint calloutBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float density = 1f;
    private int socPercent = 72;
    private double rangeKm = 85.0;
    private int healthPercent = 96;
    private int selectedNode = 0;

    public VoltOpsEvWireframeView(Context context) {
        super(context);
        init(context);
    }

    public VoltOpsEvWireframeView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public VoltOpsEvWireframeView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private float dp(float v) {
        return v * density;
    }

    private void init(Context context) {
        density = context.getResources().getDisplayMetrics().density;

        chassisStroke.setColor(0xFF8C929C);
        chassisStroke.setStyle(Paint.Style.STROKE);
        chassisStroke.setStrokeWidth(dp(1.4f));

        innerWirePaint.setColor(0xFFD0D4DC);
        innerWirePaint.setStyle(Paint.Style.STROKE);
        innerWirePaint.setStrokeWidth(dp(1f));

        batteryWirePaint.setColor(0xFFB5BCC7);
        batteryWirePaint.setStyle(Paint.Style.STROKE);
        batteryWirePaint.setStrokeWidth(dp(1.2f));

        hotspotHaloPaint.setStyle(Paint.Style.FILL);
        hotspotDotPaint.setStyle(Paint.Style.FILL);

        calloutBgPaint.setColor(0xF2FFFFFF);
        calloutBgPaint.setStyle(Paint.Style.FILL);

        calloutBorderPaint.setColor(ContextCompat.getColor(context, R.color.voltops_stroke));
        calloutBorderPaint.setStyle(Paint.Style.STROKE);
        calloutBorderPaint.setStrokeWidth(dp(1f));

        titlePaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        titlePaint.setTextSize(dp(13f));
        titlePaint.setFakeBoldText(true);

        subPaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        subPaint.setTextSize(dp(11.5f));
    }

    public void setTelemetry(int socPercent, double rangeKm, int healthPercent) {
        this.socPercent = socPercent;
        this.rangeKm = rangeKm;
        this.healthPercent = healthPercent;
        invalidate();
    }

    public void cycleNode() {
        selectedNode = (selectedNode + 1) % 3;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float yRatio = event.getY() / Math.max(1f, getHeight());
            if (yRatio < 0.35f) {
                selectedNode = 1;
            } else if (yRatio < 0.68f) {
                selectedNode = 0;
            } else {
                selectedNode = 2;
            }
            invalidate();
            return true;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        canvas.drawColor(ContextCompat.getColor(getContext(), R.color.voltops_bg));

        float cx = w * 0.42f;
        float carW = Math.min(w * 0.42f, dp(168f));
        float carH = Math.min(h * 0.84f, dp(260f));
        float left = cx - carW / 2f;
        float top = (h - carH) / 2f;
        float right = cx + carW / 2f;
        float bottom = top + carH;

        float wheelW = carW * 0.12f;
        float wheelH = carH * 0.15f;
        canvas.drawRoundRect(new RectF(left - wheelW * 0.45f, top + carH * 0.14f, left + wheelW * 0.55f, top + carH * 0.14f + wheelH), dp(6f), dp(6f), innerWirePaint);
        canvas.drawRoundRect(new RectF(right - wheelW * 0.55f, top + carH * 0.14f, right + wheelW * 0.45f, top + carH * 0.14f + wheelH), dp(6f), dp(6f), innerWirePaint);
        canvas.drawRoundRect(new RectF(left - wheelW * 0.45f, bottom - carH * 0.28f, left + wheelW * 0.55f, bottom - carH * 0.28f + wheelH), dp(6f), dp(6f), innerWirePaint);
        canvas.drawRoundRect(new RectF(right - wheelW * 0.55f, bottom - carH * 0.28f, right + wheelW * 0.45f, bottom - carH * 0.28f + wheelH), dp(6f), dp(6f), innerWirePaint);

        canvas.drawRoundRect(new RectF(left, top, right, bottom), carW * 0.26f, carH * 0.12f, chassisStroke);
        canvas.drawRoundRect(new RectF(left + dp(7f), top + dp(9f), right - dp(7f), bottom - dp(9f)), carW * 0.22f, carH * 0.1f, innerWirePaint);

        canvas.drawRoundRect(new RectF(left - dp(12f), top + carH * 0.30f, left + dp(1f), top + carH * 0.35f), dp(4f), dp(4f), chassisStroke);
        canvas.drawRoundRect(new RectF(right - dp(1f), top + carH * 0.30f, right + dp(12f), top + carH * 0.35f), dp(4f), dp(4f), chassisStroke);

        canvas.drawRoundRect(new RectF(left + carW * 0.14f, top + carH * 0.24f, right - carW * 0.14f, top + carH * 0.42f), dp(12f), dp(12f), chassisStroke);
        canvas.drawRoundRect(new RectF(left + carW * 0.17f, top + carH * 0.42f, right - carW * 0.17f, top + carH * 0.74f), dp(10f), dp(10f), innerWirePaint);

        RectF batteryPack = new RectF(left + carW * 0.22f, top + carH * 0.45f, right - carW * 0.22f, top + carH * 0.71f);
        canvas.drawRoundRect(batteryPack, dp(6f), dp(6f), batteryWirePaint);
        for (int i = 1; i <= 3; i++) {
            float cellY = batteryPack.top + (batteryPack.height() * i / 4f);
            canvas.drawLine(batteryPack.left + dp(4f), cellY, batteryPack.right - dp(4f), cellY, innerWirePaint);
        }

        RectF frontModule = new RectF(left + carW * 0.26f, top + carH * 0.08f, right - carW * 0.26f, top + carH * 0.19f);
        canvas.drawRoundRect(frontModule, dp(5f), dp(5f), innerWirePaint);
        canvas.drawLine(cx, frontModule.bottom, cx, batteryPack.top, innerWirePaint);

        RectF rearAxle = new RectF(left + carW * 0.25f, top + carH * 0.78f, right - carW * 0.25f, top + carH * 0.87f);
        canvas.drawRoundRect(rearAxle, dp(5f), dp(5f), innerWirePaint);
        canvas.drawLine(cx, batteryPack.bottom, cx, rearAxle.top, innerWirePaint);

        float dotY;
        String cardTitle;
        String cardSub1;
        String cardSub2;
        int dotColor;

        if (selectedNode == 1) {
            dotY = top + carH * 0.14f;
            cardTitle = "Thermal / HVAC";
            cardSub1 = "Heat pump: 28°C";
            cardSub2 = "Status: Optimal";
            dotColor = ContextCompat.getColor(getContext(), R.color.voltops_amber);
        } else if (selectedNode == 2) {
            dotY = top + carH * 0.82f;
            cardTitle = "e-Axle Inverter";
            cardSub1 = "Regen: Active";
            cardSub2 = "Health: 98%";
            dotColor = ContextCompat.getColor(getContext(), R.color.voltops_green);
        } else {
            dotY = top + carH * 0.56f;
            cardTitle = "HV Battery Pack";
            cardSub1 = String.format(Locale.getDefault(), "SOC: %d%% • %.0f km", socPercent, rangeKm);
            cardSub2 = "SOH: " + healthPercent + "%";
            dotColor = socPercent <= 30
                    ? ContextCompat.getColor(getContext(), R.color.voltops_amber)
                    : ContextCompat.getColor(getContext(), R.color.voltops_green);
        }

        hotspotHaloPaint.setColor(dotColor);
        hotspotHaloPaint.setAlpha(55);
        canvas.drawCircle(cx, dotY, dp(14f), hotspotHaloPaint);
        hotspotDotPaint.setColor(dotColor);
        canvas.drawCircle(cx, dotY, dp(5.5f), hotspotDotPaint);

        float cardW = Math.min(dp(156f), w * 0.44f);
        float cardH = dp(74f);
        float cardLeft = Math.min(w - cardW - dp(8f), cx + dp(18f));
        float cardTop = Math.max(dp(10f), Math.min(h - cardH - dp(44f), dotY - cardH / 2f));
        RectF calloutRect = new RectF(cardLeft, cardTop, cardLeft + cardW, cardTop + cardH);
        canvas.drawRoundRect(calloutRect, dp(14f), dp(14f), calloutBgPaint);
        canvas.drawRoundRect(calloutRect, dp(14f), dp(14f), calloutBorderPaint);

        canvas.drawText(cardTitle, cardLeft + dp(12f), cardTop + dp(22f), titlePaint);
        canvas.drawText(cardSub1, cardLeft + dp(12f), cardTop + dp(43f), subPaint);
        canvas.drawText(cardSub2, cardLeft + dp(12f), cardTop + dp(60f), subPaint);
    }
}
