package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import dev.enodia.spaces.ui.style.ConceptTypography;

final class CatalogPreviews {
    private static final int TEXT = 0xffe8ecee;
    private static final int MUTED = 0xffa4acb1;
    private static final int CYAN = 0xff9bdded;
    private static final int GREEN = 0xff86c6a4;
    private static final int SCREEN = 0xff202427;
    private static final int INSET = 0xff181c1e;
    private static final int HAIRLINE = 0xff343a3e;

    static View create(Context context, String id) {
        CatalogPreviews gallery = new CatalogPreviews(context);
        switch (id) {
            case "wallet":
                return gallery.pair(
                        gallery.wallet(R.string.market_preview_receive, R.string.market_preview_crypto,
                                R.string.market_preview_manage),
                        gallery.wallet(R.string.market_preview_assets, R.string.market_preview_manage,
                                R.string.market_preview_functions));
            case "cocoon":
                return gallery.pair(gallery.cocoonOverview(), gallery.cocoonNodes());
            default:
                return null;
        }
    }

    private final Context context;
    private final Typeface displayTypeface;

    private CatalogPreviews(Context context) {
        this.context = context;
        displayTypeface = ConceptTypography.family(context);
    }

    private View pair(View first, View second) {
        LinearLayout gallery = row();
        gallery.setGravity(Gravity.TOP);
        for (View preview : new View[]{first, second}) {
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -1, 1f);
            if (preview == second) {
                half.setMarginStart(dp(9));
            }
            gallery.addView(preview, half);
        }
        return gallery;
    }

    private View wallet(int task, int answer, int next) {
        LinearLayout screen = column();
        screen.setMinimumHeight(dp(234));
        screen.setBackground(shape(0xff3e5061, 0xff24292d, 15, HAIRLINE));
        pad(screen, 10);
        TextView title = text(task, 14, TEXT, true);
        title.setMinHeight(dp(42));
        add(screen, title, 0);
        LinearLayout messenger = column();
        messenger.setBackground(shape(INSET, INSET, 12, HAIRLINE));
        pad(messenger, 8);
        LinearLayout brand = row();
        ImageView mark = icon(R.drawable.extension_wallet);
        mark.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mark.setBackground(shape(INSET, INSET, 5, 0));
        mark.setClipToOutline(true);
        brand.addView(mark, box(18));
        TextView brandTitle = text("Wallet", 9, TEXT, true);
        brandTitle.setPadding(dp(5), 0, 0, 0);
        brand.addView(brandTitle);
        add(messenger, brand, 0);
        TextView outgoing = text(task, 8, TEXT, true);
        pad(outgoing, 7);
        outgoing.setBackground(shape(0xff263034, 0xff263034, 9, 0));
        LinearLayout.LayoutParams bubble = new LinearLayout.LayoutParams(-1, -2);
        bubble.topMargin = dp(12);
        bubble.setMarginStart(dp(12));
        messenger.addView(outgoing, bubble);
        LinearLayout incoming = row();
        pad(incoming, 6);
        incoming.setBackground(shape(INSET, INSET, 8, HAIRLINE));
        ImageView check = icon(R.drawable.identity_ic_check);
        check.setColorFilter(CYAN);
        incoming.addView(check, box(10));
        TextView reply = text(answer, 8, TEXT, true);
        reply.setPadding(dp(4), 0, 0, 0);
        incoming.addView(reply, new LinearLayout.LayoutParams(0, -2, 1f));
        add(messenger, incoming, 8);
        TextView option = text(next, 7, CYAN, false);
        option.setGravity(Gravity.CENTER);
        pad(option, 5);
        option.setBackground(shape(0xff263034, 0xff263034, 7, 0));
        add(messenger, option, 8);
        add(screen, messenger, 3);
        return screen;
    }

    private View cocoonOverview() {
        LinearLayout screen = cocoonScreen();
        add(screen, caption(text("Cocoon", 9, TEXT, true), "⋮"), 0);
        add(screen, income(R.string.market_preview_earnings, true), 9);
        LinearLayout metrics = row();
        metrics.addView(metric("2", R.string.market_preview_nodes), new LinearLayout.LayoutParams(0, -2, 1f));
        metrics.addView(metric("18 420", R.string.market_preview_requests), new LinearLayout.LayoutParams(0, -2, 1f));
        metrics.addView(metric(context.getString(R.string.market_preview_uptime_value), R.string.market_preview_uptime),
                new LinearLayout.LayoutParams(0, -2, 1f));
        add(screen, metrics, 8);
        LinearLayout connect = column();
        connect.setBackground(shape(0xff373047, 0xff373047, 10, 0xff50465e));
        pad(connect, 7);
        add(connect, text(R.string.cocoon_connect, 9, TEXT, true), 0);
        add(connect, text(R.string.market_preview_worker, 6, MUTED, false), 3);
        TextView connectLabel = text(R.string.market_preview_connect, 7, 0xff243237, true);
        connectLabel.setGravity(Gravity.CENTER);
        pad(connectLabel, 4);
        connectLabel.setBackground(shape(CYAN, CYAN, 6, 0));
        add(connect, connectLabel, 6);
        add(screen, connect, 8);
        add(screen, caption(text(R.string.cocoon_wallet, 8, MUTED, false), "✓"), 8);
        return screen;
    }

    private View cocoonNodes() {
        LinearLayout screen = cocoonScreen();
        add(screen, caption(text(R.string.cocoon_my_nodes, 9, TEXT, true), "+"), 0);
        add(screen, text(R.string.market_preview_control, 14, TEXT, true), 8);
        add(screen, text(R.string.market_preview_status, 9, MUTED, false), 5);
        add(screen, node(1), 9);
        add(screen, node(2), 7);
        add(screen, income(R.string.market_preview_month, false), 7);
        return screen;
    }

    private LinearLayout cocoonScreen() {
        LinearLayout screen = column();
        screen.setMinimumHeight(dp(261));
        screen.setBackground(shape(SCREEN, INSET, 14, HAIRLINE));
        pad(screen, 9);
        return screen;
    }

    private View caption(TextView title, String symbol) {
        LinearLayout caption = row();
        caption.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView mark = text(symbol, 13, MUTED, false);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        caption.addView(mark);
        return caption;
    }

    private View income(int label, boolean withBars) {
        FrameLayout frame = new FrameLayout(context);
        frame.setMinimumHeight(dp(withBars ? 63 : 52));
        frame.setBackground(shape(0xff624d8d, 0xff27253b, 10, 0));
        LinearLayout labels = column();
        pad(labels, 8);
        add(labels, text(label, 7, 0xffded8ed, false), 0);
        add(labels, text(R.string.cocoon_sample_amount, 15, 0xfff2edf9, true), 4);
        if (withBars) {
            add(labels, text(R.string.market_preview_growth, 6, GREEN, false), 4);
            LinearLayout bars = row();
            bars.setGravity(Gravity.BOTTOM);
            for (int height : new int[]{8, 13, 18, 26, 34, 43}) {
                View bar = new View(context);
                bar.setBackground(shape(0xffa791d7, 0xff735baa, 2, 0));
                LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(4), dp(height));
                size.setMarginStart(dp(2));
                bars.addView(bar, size);
            }
            bars.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            FrameLayout.LayoutParams graph = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM);
            graph.setMarginEnd(dp(6));
            graph.bottomMargin = dp(6);
            frame.addView(bars, graph);
            labels.setPadding(dp(8), dp(8), dp(38), dp(8));
        }
        frame.addView(labels, new FrameLayout.LayoutParams(-1, -2));
        return frame;
    }

    private View metric(String value, int label) {
        LinearLayout metric = column();
        TextView number = text(value, 9, TEXT, true);
        TextView caption = text(label, 6, MUTED, false);
        number.setGravity(Gravity.CENTER);
        caption.setGravity(Gravity.CENTER);
        add(metric, number, 0);
        add(metric, caption, 2);
        return metric;
    }

    private View node(int number) {
        LinearLayout node = row();
        node.setMinimumHeight(dp(39));
        pad(node, 7);
        node.setBackground(shape(INSET, INSET, 8, HAIRLINE));
        ImageView glyph = icon(R.drawable.space_ui_layers);
        glyph.setColorFilter(CYAN);
        node.addView(glyph, box(13));
        LinearLayout labels = column();
        labels.setPadding(dp(6), 0, 0, 0);
        add(labels, text(context.getString(R.string.cocoon_default_server, number), 8, TEXT, true), 0);
        add(labels, text(R.string.market_preview_running, 6, GREEN, false), 2);
        node.addView(labels, new LinearLayout.LayoutParams(0, -2, 1f));
        return node;
    }

    private GradientDrawable shape(int start, int end, int radius, int border) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TR_BL, new int[]{start, end});
        shape.setCornerRadius(dp(radius));
        if (border != 0) {
            shape.setStroke(dp(1), border);
        }
        return shape;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private ImageView icon(int id) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(id);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return icon;
    }

    private TextView text(int id, float size, int color, boolean bold) {
        return text(context.getString(id), size, color, bold);
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setIncludeFontPadding(false);
        text.setTypeface(ConceptTypography.weight(displayTypeface, bold ? 650 : 400));
        return text;
    }

    private LinearLayout.LayoutParams box(int size) {
        return new LinearLayout.LayoutParams(dp(size), dp(size));
    }

    private void add(LinearLayout column, View view, int top) {
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        position.topMargin = dp(top);
        column.addView(view, position);
    }

    private void pad(View view, int all) {
        int pixels = dp(all);
        view.setPadding(pixels, pixels, pixels, pixels);
    }

    private int dp(int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }
}
