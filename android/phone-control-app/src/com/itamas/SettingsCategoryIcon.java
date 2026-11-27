package com.itamas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Settings illustrations with distinct silhouettes and colors. */
public final class SettingsCategoryIcon extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int category, color;

    public SettingsCategoryIcon(Context context, int category, int color) {
        super(context);
        this.category = category; this.color = color;
        setContentDescription(new String[]{"Connections", "Calls and Audio", "Messages",
                "Agent and Permissions", "App and Support", "System health", "Diagnostics", "Setup guide", "App updates"}[category]);
    }

    @Override protected void onDraw(Canvas canvas) {
        float scale = Math.min(getWidth(), getHeight()) / 48f;
        canvas.save(); canvas.translate((getWidth() - 48 * scale) / 2, (getHeight() - 48 * scale) / 2);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.FILL); paint.setColor(color); paint.setAlpha(35);
        canvas.drawRoundRect(new RectF(1, 1, 47, 47), 15, 15, paint);
        paint.setAlpha(255); paint.setColor(color); paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND); paint.setStrokeWidth(3);
        paint.setStyle(Paint.Style.STROKE);
        Path path = new Path();
        switch (category) {
            case 0 -> { // Radio arcs
                canvas.drawArc(new RectF(11, 13, 37, 36), 222, 96, false, paint);
                canvas.drawArc(new RectF(16, 20, 32, 35), 222, 96, false, paint);
                paint.setStyle(Paint.Style.FILL); canvas.drawCircle(24, 34, 3, paint);
            }
            case 1 -> { // Handset
                path.moveTo(16, 12); path.cubicTo(12, 15, 15, 28, 22, 34);
                path.cubicTo(29, 40, 36, 36, 37, 32); path.lineTo(30, 28);
                path.lineTo(26, 32); path.cubicTo(22, 29, 20, 27, 18, 23);
                path.lineTo(22, 19); path.close(); canvas.drawPath(path, paint);
            }
            case 2 -> { // Message bubble
                canvas.drawRoundRect(new RectF(10, 12, 38, 33), 6, 6, paint);
                path.moveTo(16, 33); path.lineTo(16, 38); path.lineTo(24, 33);
                canvas.drawPath(path, paint);
                canvas.drawLine(16, 20, 32, 20, paint);
                canvas.drawLine(16, 26, 27, 26, paint);
            }
            case 3 -> { // Shield
                path.moveTo(24, 10); path.lineTo(36, 15); path.lineTo(34, 29);
                path.quadTo(32, 36, 24, 39); path.quadTo(16, 36, 14, 29);
                path.lineTo(12, 15); path.close(); canvas.drawPath(path, paint);
                canvas.drawLine(19, 24, 23, 28, paint); canvas.drawLine(23, 28, 30, 20, paint);
            }
            case 4 -> { // Information
                canvas.drawCircle(24, 24, 14, paint);
                canvas.drawLine(24, 22, 24, 32, paint);
                paint.setStyle(Paint.Style.FILL); canvas.drawCircle(24, 16, 2, paint);
            }
            case 5 -> { // Health pulse
                canvas.drawRoundRect(new RectF(9, 12, 39, 36), 7, 7, paint);
                path.moveTo(13, 25); path.lineTo(18, 25); path.lineTo(21, 18);
                path.lineTo(26, 31); path.lineTo(29, 24); path.lineTo(35, 24);
                canvas.drawPath(path, paint);
            }
            case 6 -> { // Diagnostics: magnifying glass over signal trace
                canvas.drawCircle(22, 21, 10, paint);
                canvas.drawLine(29, 29, 37, 37, paint);
                canvas.drawLine(17, 23, 20, 23, paint);
                canvas.drawLine(20, 23, 22, 18, paint);
                canvas.drawLine(22, 18, 25, 25, paint);
                canvas.drawLine(25, 25, 28, 21, paint);
            }
            case 7 -> { // Setup: checked steps
                canvas.drawRoundRect(new RectF(11, 10, 37, 39), 4, 4, paint);
                canvas.drawLine(21, 17, 32, 17, paint);
                canvas.drawLine(21, 25, 32, 25, paint);
                canvas.drawLine(21, 33, 32, 33, paint);
                for (int y : new int[]{17, 25, 33}) {
                    canvas.drawLine(15, y, 16.5f, y + 1.5f, paint);
                    canvas.drawLine(16.5f, y + 1.5f, 19, y - 2, paint);
                }
            }
            case 8 -> { // App update: down arrow entering a tray
                canvas.drawArc(new RectF(12, 9, 36, 33), 207, 285, false, paint);
                canvas.drawLine(24, 16, 24, 31, paint);
                canvas.drawLine(18, 25, 24, 31, paint);
                canvas.drawLine(30, 25, 24, 31, paint);
                canvas.drawLine(13, 37, 35, 37, paint);
            }
            default -> { canvas.drawCircle(24, 24, 11, paint); }

        }
        canvas.restore();
    }
}
