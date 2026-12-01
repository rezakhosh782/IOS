package com.itamas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Compact QR shortcut for the connection dock. */
public final class QRShortcutView extends View {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;

    public QRShortcutView(Context context, int color) {
        super(context);
        this.color = color;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float unit = Math.min(getWidth(), getHeight()) / 42f;
        float x = (getWidth() - 20f * unit) / 2f;
        float y = (getHeight() - 20f * unit) / 2f;
        ink.setColor(color);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(1.8f * unit);
        finder(canvas, x, y, unit);
        finder(canvas, x + 14 * unit, y, unit);
        finder(canvas, x, y + 14 * unit, unit);
        ink.setStyle(Paint.Style.FILL);
        int[][] pixels = {{9, 2}, {10, 2}, {9, 5}, {12, 7}, {8, 9}, {11, 10},
                {15, 9}, {19, 9}, {9, 13}, {12, 13}, {10, 16}, {14, 15}, {18, 14},
                {14, 19}, {17, 18}, {19, 19}};
        for (int[] p : pixels) canvas.drawRect(x + p[0] * unit, y + p[1] * unit,
                x + (p[0] + 1.8f) * unit, y + (p[1] + 1.8f) * unit, ink);
    }

    private void finder(Canvas canvas, float x, float y, float u) {
        canvas.drawRoundRect(x, y, x + 6*u, y + 6*u, u, u, ink);
        ink.setStyle(Paint.Style.FILL);
        canvas.drawRect(x + 2*u, y + 2*u, x + 4*u, y + 4*u, ink);
        ink.setStyle(Paint.Style.STROKE);
    }
}
