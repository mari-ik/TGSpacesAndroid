package dev.enodia.spaces.demo;

import android.content.Context;
import android.widget.TextView;

final class LiveMetrics {
    // The approved Android Mini App renders its layout at 70 percent of its web CSS size.
    private static final float ANDROID_REFERENCE_SCALE = .7f;

    private LiveMetrics() {
    }

    static int pixels(Context context, float reference) {
        return Math.round(context.getResources().getDisplayMetrics().density * projected(reference));
    }

    static float projected(float reference) {
        return reference * ANDROID_REFERENCE_SCALE;
    }

    static float reference(float nativeDp) {
        return nativeDp / ANDROID_REFERENCE_SCALE;
    }

    static void style(TextView view, float size, int weight) {
        view.setTextSize(projected(size));
        view.setTypeface(view.getResources().getFont(R.font.manrope));
        view.setFontVariationSettings("'wght' " + weight);
        view.setIncludeFontPadding(false);
    }

    static void lineHeight(TextView view, float ratio) {
        int fontHeight = view.getPaint().getFontMetricsInt(null);
        view.setLineSpacing(Math.round(view.getTextSize() * ratio) - fontHeight, 1f);
    }
}
