package io.github.gperezvan.taskswidget;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/** Draws on a canvas that is already scaled to dp. */
final class CanvasPen implements Pen {
    private final Canvas canvas;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);

    CanvasPen(Canvas canvas) {
        this.canvas = canvas;
    }

    private Paint fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        return paint;
    }

    @Override
    public void rect(float x, float y, float w, float h, float radius, int color) {
        float r = Math.min(radius, Math.min(w, h) / 2);
        canvas.drawRoundRect(x, y, x + w, y + h, r, r, fill(color));
    }

    @Override
    public void arc(float cx, float cy, float r, float start, float sweep, float stroke, int color) {
        fill(color).setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(stroke);
        canvas.drawArc(cx - r, cy - r, cx + r, cy + r, start, sweep, false, paint);
    }

    @Override
    public void triangle(float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        path.lineTo(x3, y3);
        path.close();
        canvas.drawPath(path, fill(color));
    }

    private void font(float size, int weight) {
        paint.setTextSize(size);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, weight, false));
    }

    @Override
    public float width(String text, float size, int weight) {
        font(size, weight);
        return paint.measureText(text);
    }

    @Override
    public void text(String text, float x, float baseline, float size, int weight, int color) {
        font(size, weight);
        canvas.drawText(text, x, baseline, fill(color));
    }
}
