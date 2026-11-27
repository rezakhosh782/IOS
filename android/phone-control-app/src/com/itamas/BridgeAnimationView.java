package com.itamas;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Lightweight, lifecycle-aware connection indicator: idle, pairing, verified. */
public final class BridgeAnimationView extends View {
    public static final int OFFLINE = 0, CONNECTING = 1, CONNECTED = 2, BLUETOOTH_OFF = 3;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator animator;
    private float phase;
    private int mode = OFFLINE;
    private final boolean dark;

    public BridgeAnimationView(Context context, boolean dark) {
        super(context);
        this.dark = dark;
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setMode(int next) {
        if (mode == next) return;
        mode = next;
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1800);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(value -> {
            phase = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) { animator.cancel(); animator = null; }
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float unit = getResources().getDisplayMetrics().density;
        float width = getWidth(), height = getHeight();
        float y = height * 0.42f, left = width * 0.20f, right = width * 0.80f;
        float phoneW = Math.min(35 * unit, width * 0.16f), phoneH = Math.min(56 * unit, height * 0.57f);
        int main = mode == CONNECTED ? Color.rgb(57, 211, 156)
                : mode == CONNECTING ? Color.rgb(255, 179, 82)
                : dark ? Color.rgb(145, 159, 193) : Color.rgb(102, 119, 154);
        paint.setStyle(Paint.Style.STROKE);
        if (mode == OFFLINE || mode == BLUETOOTH_OFF) {
            for (float center : new float[]{left, right}) {
                float wave = (phase + (center == left ? 0f : 0.5f)) % 1f;
                paint.setStrokeWidth(1.8f * unit);
                paint.setColor(center == left ? Color.rgb(255, 124, 117) : Color.rgb(122, 169, 255));
                paint.setAlpha((int) (130 * (1 - wave)));
                canvas.drawCircle(center, y, (27 + wave * 29) * unit, paint);
            }
        }
        for (float center : new float[]{left, right}) {
            for (int ring = 0; ring < 2; ring++) {
                paint.setStrokeWidth(1.2f * unit);
                paint.setColor(main);
                paint.setAlpha(mode == OFFLINE || mode == BLUETOOTH_OFF
                        ? (int) (25 + 40 * Math.abs(phase - 0.5f) * 2) : (int) (85 - 55 * phase));
                canvas.drawCircle(center, y, (34 + ring * 10 + (mode == OFFLINE ? 0 : 5 * phase)) * unit, paint);
            }
        }
        paint.setAlpha(255);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.4f * unit);
        paint.setStrokeCap(Paint.Cap.ROUND); paint.setColor(main);
        for (float center : new float[]{left, right}) {
            canvas.drawRoundRect(new RectF(center - phoneW / 2, y - phoneH / 2,
                    center + phoneW / 2, y + phoneH / 2), 8 * unit, 8 * unit, paint);
            if (center == left) {
                // Center punch-hole camera and compact status strip.
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(center, y - phoneH / 2 + 6 * unit, 2.4f * unit, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.2f * unit);
                canvas.drawLine(center - 9 * unit, y - phoneH / 2 + 6 * unit,
                        center - 5 * unit, y - phoneH / 2 + 6 * unit, paint);
                canvas.drawLine(center + 5 * unit, y - phoneH / 2 + 6 * unit,
                        center + 9 * unit, y - phoneH / 2 + 6 * unit, paint);
                paint.setStrokeWidth(2.4f * unit);
            } else {
                canvas.drawLine(center - 5 * unit, y - phoneH / 2 + 5 * unit,
                        center + 5 * unit, y - phoneH / 2 + 5 * unit, paint);
            }
        }
        float start = left + phoneW / 2 + 13 * unit, end = right - phoneW / 2 - 13 * unit;
        if (mode == OFFLINE || mode == BLUETOOTH_OFF) {
            paint.setColor(Color.rgb(255, 133, 111));
            paint.setAlpha(140 + (int) (100 * Math.abs(phase - .5f) * 2));
            float gap = (float) Math.sin(phase * Math.PI * 2) * 4 * unit;
            canvas.drawLine(start, y, (start + end) / 2 - (14 + gap / unit) * unit, y, paint);
            canvas.drawLine((start + end) / 2 + (14 + gap / unit) * unit, y, end, y, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(start + (end - start) * phase, y - 8 * unit, 2.3f * unit, paint);
            paint.setAlpha(255);
        } else {
            canvas.drawLine(start, y, end, y, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(mode == CONNECTING ? 115 : 65);
            canvas.drawCircle(start + (end - start) * phase, y,
                    mode == CONNECTING ? 10 * unit : 8 * unit, paint);
            paint.setAlpha(255);
            canvas.drawCircle(start + (end - start) * phase, y, 4 * unit, paint);
        }
        if (mode == CONNECTED || mode == CONNECTING) {
            // A second lane carries the return pulse toward Android.
            float lane = y + 9 * unit;
            paint.setColor(main);
            paint.setAlpha(54);
            paint.setStrokeWidth(unit);
            canvas.drawLine(start, lane, end, lane, paint);
            paint.setAlpha(220);
            canvas.drawCircle(end - (end - start) * phase, lane, 2.5f * unit, paint);
        }
        float middle = (start + end) / 2;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dark ? Color.rgb(31, 31, 31) : Color.rgb(235, 241, 255));
        canvas.drawCircle(middle, y, 15 * unit, paint);
        paint.setColor(mode == BLUETOOTH_OFF ? Color.rgb(255, 104, 108) : main);
        if (mode == BLUETOOTH_OFF) paint.setAlpha(185 + (int) (70 * Math.abs(phase - 0.5f) * 2));
        canvas.drawCircle(middle, y, 12 * unit, paint);
        paint.setAlpha(255);
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.8f * unit);
        if (mode == BLUETOOTH_OFF) {
            canvas.drawLine(middle - 4 * unit, y - 4 * unit, middle + 4 * unit, y + 4 * unit, paint);
            canvas.drawLine(middle + 4 * unit, y - 4 * unit, middle - 4 * unit, y + 4 * unit, paint);
        } else if (mode == CONNECTED) {
            canvas.drawLine(middle - 5 * unit, y, middle - unit, y + 4 * unit, paint);
            canvas.drawLine(middle - unit, y + 4 * unit, middle + 6 * unit, y - 4 * unit, paint);
        } else if (mode == CONNECTING) {
            canvas.drawArc(middle - 6 * unit, y - 6 * unit, middle + 6 * unit, y + 6 * unit,
                    phase * 360, 245, false, paint);
        } else {
            paint.setStrokeWidth(2.2f * unit);
            canvas.drawLine(middle - 5 * unit, y - 5 * unit,
                    middle + 5 * unit, y + 5 * unit, paint);
            canvas.drawLine(middle + 5 * unit, y - 5 * unit,
                    middle - 5 * unit, y + 5 * unit, paint);
        }
        paint.setStyle(Paint.Style.FILL); paint.setColor(dark ? Color.rgb(239, 244, 255) : Color.rgb(49, 62, 96));
        paint.setTextSize(11 * unit); paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("Android", left, height - 4 * unit, paint);
        canvas.drawText("iPhone", right, height - 4 * unit, paint);
    }
}
