package dev.enodia.spaces.ui.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Small native glyphs for labels whose artwork is supplied by the host theme. */
final class HomeIcon extends Drawable {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final String key;
    private final int size;
    private final boolean rtl;

    HomeIcon(Context context, String key, int color) {
        this.key = key == null ? "" : key;
        size = Math.round(24 * context.getResources().getDisplayMetrics().density);
        rtl = context.getResources().getConfiguration().getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL;
        ink.setColor(color);
        ink.setStrokeWidth(1.65f);
        ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(bounds.width() / 24f, bounds.height() / 24f);
        if (rtl && (key.equals("back") || key.equals("arrow"))) {
            canvas.translate(24, 0);
            canvas.scale(-1, 1);
        }
        ink.setStyle(Paint.Style.STROKE);
        switch (key) {
            case "back":
                open(canvas, 14, 5, 7, 12, 14, 19);
                break;
            case "arrow":
                open(canvas, 9, 5, 16, 12, 9, 19);
                break;
            case "down":
                open(canvas, 5, 9, 12, 16, 19, 9);
                break;
            case "more":
                ink.setStyle(Paint.Style.FILL);
                canvas.drawCircle(5, 12, 1.7f, ink);
                canvas.drawCircle(12, 12, 1.7f, ink);
                canvas.drawCircle(19, 12, 1.7f, ink);
                break;
            case "close":
                open(canvas, 6, 6, 18, 18);
                open(canvas, 18, 6, 6, 18);
                break;
            case "check":
                open(canvas, 5, 12, 9, 16, 19, 6);
                break;
            case "verified":
                canvas.drawCircle(12, 12, 8, ink);
                open(canvas, 8, 12, 11, 15, 16, 9);
                break;
            case "search":
                canvas.drawCircle(10.5f, 10.5f, 5.8f, ink);
                open(canvas, 15, 15, 20, 20);
                break;
            case "bookmark":
                closed(canvas, 6, 4, 18, 4, 18, 20, 12, 16, 6, 20);
                break;
            case "chat":
                closed(canvas, 4, 5, 20, 5, 20, 16, 11, 16, 6, 20, 6, 16, 4, 16);
                break;
            case "bot":
                round(canvas, 4, 7, 20, 20, 4);
                open(canvas, 12, 4, 12, 7);
                canvas.drawCircle(9, 13, .8f, ink);
                canvas.drawCircle(15, 13, .8f, ink);
                break;
            case "layers":
                closed(canvas, 3, 8, 12, 4, 21, 8, 12, 12);
                open(canvas, 3, 12, 12, 16, 21, 12);
                open(canvas, 3, 16, 12, 20, 21, 16);
                break;
            case "send":
                closed(canvas, 3, 10, 21, 4, 17, 20, 11, 15, 8, 18, 8, 13);
                open(canvas, 8, 13, 16, 8);
                break;
            case "grid":
                round(canvas, 4, 4, 10, 10, 1.15f);
                round(canvas, 14, 4, 20, 10, 1.15f);
                round(canvas, 4, 14, 10, 20, 1.15f);
                round(canvas, 14, 14, 20, 20, 1.15f);
                break;
            case "sparkle":
                closed(canvas, 11, 3, 13.2f, 8.8f, 19, 11, 13.2f, 13.2f, 11, 19,
                        8.8f, 13.2f, 3, 11, 8.8f, 8.8f);
                open(canvas, 19, 16, 19, 21);
                open(canvas, 16.5f, 18.5f, 21.5f, 18.5f);
                break;
            case "star_filled":
                ink.setStyle(Paint.Style.FILL);
                // Fall through to the shared star path.
            case "star":
                closed(canvas, 12, 3, 14.7f, 8.5f, 21, 9.2f, 16.1f, 13.6f, 17.4f, 20,
                        12, 16.9f, 6.6f, 20, 7.9f, 13.6f, 3, 9.2f, 9.3f, 8.5f);
                break;
            case "gift":
                round(canvas, 4, 8, 20, 12, 1.5f);
                open(canvas, 6, 12, 6, 20, 18, 20, 18, 12);
                open(canvas, 12, 8, 12, 20);
                round(canvas, 7, 4, 12, 8, 2);
                round(canvas, 12, 4, 17, 8, 2);
                break;
            case "ton":
                closed(canvas, 4, 5, 20, 5, 12, 20);
                open(canvas, 12, 5, 12, 20);
                break;
            case "fragment":
                closed(canvas, 12, 3, 20, 9, 16, 20, 7, 17, 4, 8);
                open(canvas, 4, 8, 12, 10, 20, 9);
                open(canvas, 12, 3, 12, 10, 7, 17);
                break;
            case "briefcase":
                round(canvas, 3, 7, 21, 20, 2);
                open(canvas, 9, 7, 9, 4, 15, 4, 15, 7);
                open(canvas, 3, 12, 10, 14, 14, 14, 21, 12);
                break;
            case "sliders":
            case "settings":
                open(canvas, 4, 6, 20, 6);
                open(canvas, 4, 12, 20, 12);
                open(canvas, 4, 18, 20, 18);
                open(canvas, 8, 4, 8, 8);
                open(canvas, 15, 10, 15, 14);
                open(canvas, 10, 16, 10, 20);
                break;
            case "share":
                canvas.drawCircle(5, 12, 2, ink);
                canvas.drawCircle(18, 5, 2, ink);
                canvas.drawCircle(18, 19, 2, ink);
                open(canvas, 7, 11, 16, 6);
                open(canvas, 7, 13, 16, 18);
                break;
            case "calendar":
                round(canvas, 4, 5, 20, 20, 2);
                open(canvas, 4, 10, 20, 10);
                open(canvas, 8, 3, 8, 7);
                open(canvas, 16, 3, 16, 7);
                break;
            case "bell":
                round(canvas, 7, 5, 17, 17, 4);
                open(canvas, 4, 17, 20, 17);
                open(canvas, 10, 20, 14, 20);
                break;
            case "image":
                round(canvas, 4, 4, 20, 20, 2);
                canvas.drawCircle(16, 8, 1.3f, ink);
                open(canvas, 5, 17, 10, 11, 14, 15, 16, 13, 20, 17);
                break;
            case "folder":
                closed(canvas, 4, 5, 10, 5, 12, 8, 20, 8, 20, 19, 4, 19);
                break;
            case "users":
                canvas.drawCircle(9, 8, 3, ink);
                canvas.drawCircle(17, 9, 2.5f, ink);
                canvas.drawArc(3, 13, 15, 24, 180, 180, false, ink);
                canvas.drawArc(14, 14, 22, 23, 225, 130, false, ink);
                break;
            case "list":
            case "note":
                round(canvas, 5, 4, 19, 20, 2);
                open(canvas, 8, 8, 16, 8);
                open(canvas, 8, 12, 16, 12);
                open(canvas, 8, 16, 14, 16);
                break;
            case "market_banner":
                round(canvas, 3, 8, 12, 17, 2);
                round(canvas, 12, 6, 21, 15, 2);
                canvas.drawCircle(12, 12, 3, ink);
                break;
            default:
                round(canvas, 5, 5, 19, 19, 3);
                break;
        }
        canvas.restore();
    }

    private void round(Canvas canvas, float left, float top, float right, float bottom, float radius) {
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, ink);
    }

    private void open(Canvas canvas, float... coordinates) {
        drawPath(canvas, false, coordinates);
    }

    private void closed(Canvas canvas, float... coordinates) {
        drawPath(canvas, true, coordinates);
    }

    private void drawPath(Canvas canvas, boolean closed, float[] coordinates) {
        path.rewind();
        path.moveTo(coordinates[0], coordinates[1]);
        for (int index = 2; index < coordinates.length; index += 2) {
            path.lineTo(coordinates[index], coordinates[index + 1]);
        }
        if (closed) {
            path.close();
        }
        canvas.drawPath(path, ink);
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {
        ink.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        ink.setColorFilter(filter);
        invalidateSelf();
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
