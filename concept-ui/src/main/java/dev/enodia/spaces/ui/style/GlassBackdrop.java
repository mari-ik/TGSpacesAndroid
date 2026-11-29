package dev.enodia.spaces.ui.style;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;

@TargetApi(Build.VERSION_CODES.S)
public final class GlassBackdrop extends View {
    private final View source;
    private final boolean trackScroll;
    private final int[] sourcePosition = new int[2];
    private final int[] backdropPosition = new int[2];
    private final ViewTreeObserver.OnScrollChangedListener redraw = this::postInvalidateOnAnimation;
    private ViewTreeObserver observer;

    public static View create(Context context, View source, float radius, boolean trackScroll) {
        if (source == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return null;
        }
        return new GlassBackdrop(context, source, radius, trackScroll);
    }

    private GlassBackdrop(Context context, View source, float radiusDp, boolean trackScroll) {
        super(context);
        this.source = source;
        this.trackScroll = trackScroll;
        float radius = radiusDp * context.getResources().getDisplayMetrics().density;
        setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (trackScroll) {
            observer = getViewTreeObserver();
            observer.addOnScrollChangedListener(redraw);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (observer != null && observer.isAlive()) {
            observer.removeOnScrollChangedListener(redraw);
        }
        observer = null;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(0xff14171a);
        if (!canvas.isHardwareAccelerated() || !source.isAttachedToWindow()) {
            return;
        }
        source.getLocationOnScreen(sourcePosition);
        getLocationOnScreen(backdropPosition);
        int state = canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());
        canvas.translate(sourcePosition[0] - backdropPosition[0] - source.getScrollX(),
                sourcePosition[1] - backdropPosition[1] - source.getScrollY());
        source.draw(canvas);
        canvas.restoreToCount(state);
    }
}
