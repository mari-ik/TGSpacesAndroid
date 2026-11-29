package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static dev.enodia.spaces.demo.ReadingWidgets.PRIMARY;
import static dev.enodia.spaces.demo.ReadingWidgets.SECONDARY;

final class ReadingPage {
    private final Context context;
    private final ReadingSession reading;
    private final ReadingFlow.Host host;
    private final ReadingWidgets widgets;
    private LinearLayout body;

    ReadingPage(Context context, ReadingSession reading, ReadingFlow.Host host, ReadingWidgets widgets) {
        this.context = context;
        this.reading = reading;
        this.host = host;
        this.widgets = widgets;
    }

    LinearLayout body() {
        return body;
    }

    View start(String key, String title) {
        LinearLayout header = new LinearLayout(context);
        Button back = widgets.button("‹", host::back);
        back.setContentDescription(widgets.get(R.string.home_back));
        header.addView(back, new LinearLayout.LayoutParams(widgets.dp(48), widgets.dp(48)));
        TextView heading = widgets.text(title, 20, PRIMARY, true);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(heading, new LinearLayout.LayoutParams(0, widgets.dp(48), 1));
        return start(key, header);
    }

    View start(String key, View header) {
        LinearLayout page = widgets.column();
        page.addView(header);
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        body = widgets.column();
        body.setPadding(widgets.dp(16), widgets.dp(9), widgets.dp(16), widgets.dp(16));
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        int offset = reading.offset(key);
        scroll.post(() -> scroll.scrollTo(0, offset));
        scroll.setOnScrollChangeListener((view, x, y, previousX, previousY) -> reading.offset(key, y));
        return page;
    }

    void artwork(String key, int height) {
        Drawable drawable = widgets.drawable(key);
        if (drawable != null) {
            ImageView view = new ImageView(context);
            view.setImageDrawable(drawable);
            view.setScaleType(ImageView.ScaleType.FIT_CENTER);
            view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            body.addView(view, new LinearLayout.LayoutParams(-1, widgets.dp(height)));
        }
    }

    void heading(String title) {
        TextView label = widgets.text(title, 25, PRIMARY, true);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            label.setAccessibilityHeading(true);
        }
        add(label, 9);
    }

    void paragraph(String copy) {
        if (!copy.isEmpty()) {
            add(widgets.text(copy, 16, SECONDARY, false), 12);
        }
    }

    void cardText(String title, String detail) {
        LinearLayout panel = widgets.column();
        panel.setPadding(widgets.dp(13), widgets.dp(11), widgets.dp(13), widgets.dp(11));
        panel.setBackground(widgets.surface());
        panel.addView(widgets.text(title, 16, PRIMARY, true));
        if (!detail.isEmpty()) {
            panel.addView(widgets.text(detail, 15, SECONDARY, false));
        }
        add(panel, 8);
    }

    void add(View view, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = widgets.dp(gap);
        body.addView(view, params);
    }

}
