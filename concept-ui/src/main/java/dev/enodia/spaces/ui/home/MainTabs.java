package dev.enodia.spaces.ui.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.function.BiConsumer;

import dev.enodia.spaces.ui.style.GlassBackdrop;

public final class MainTabs {
    private static final int BUTTON_HEIGHT = 48;
    private static final int BAR_PADDING = 3;
    private static final int TOP_MARGIN = 3;
    private static final int BOTTOM_MARGIN = 7;
    private static final int RADIUS = 27;

    public static int height(Context context) {
        return barHeight(context) + dp(context, TOP_MARGIN) + dp(context, BOTTOM_MARGIN);
    }

    private static int barHeight(Context context) {
        return dp(context, BUTTON_HEIGHT) + dp(context, BAR_PADDING) * 2;
    }

    public static final class Tab {
        public final String id;
        public final String label;
        public final String icon;
        public final int artwork;
        public final boolean showLabel;

        public Tab(String id, String label, String icon, int artwork) {
            this(id, label, icon, artwork, true);
        }

        public Tab(String id, String label, String icon, int artwork, boolean showLabel) {
            this.id = id;
            this.label = label;
            this.icon = icon;
            this.artwork = artwork;
            this.showLabel = showLabel;
        }
    }

    public static View create(Context context, List<Tab> tabs, String selection,
                              BiConsumer<String, View> route) {
        return create(context, tabs, selection, null, route);
    }

    public static View create(Context context, List<Tab> tabs, String selection, View behind,
                              BiConsumer<String, View> route) {
        View backdrop = GlassBackdrop.create(context, behind, 10f, true);
        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                backdrop == null ? new int[]{0xcb272c30, 0xb81a1e21}
                        : new int[]{0x76272c30, 0x781a1e21});
        glass.setCornerRadius(dp(context, RADIUS));
        glass.setStroke(1, 0x13e8ecee);
        bar.setBackground(glass);
        bar.setClipToOutline(true);
        int barPadding = dp(context, BAR_PADDING);
        bar.setPadding(dp(context, 5), barPadding, dp(context, 5), barPadding);
        for (Tab tab : tabs) {
            boolean selected = tab.id.equals(selection);
            int color = selected ? 0xff99d6e8 : 0xffa4acb1;
            LinearLayout button = new LinearLayout(context);
            button.setOrientation(LinearLayout.VERTICAL);
            button.setGravity(Gravity.CENTER);
            button.setFocusable(true);
            button.setSelected(selected);
            button.setContentDescription(tab.label);
            button.setBackground(background(context));
            button.setOnClickListener(view -> route.accept(tab.id, view));
            ImageView icon = new ImageView(context);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if (tab.artwork != 0) {
                icon.setImageResource(tab.artwork);
                icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
                GradientDrawable outline = new GradientDrawable();
                outline.setShape(GradientDrawable.OVAL);
                outline.setColor(Color.BLACK);
                icon.setBackground(outline);
                icon.setClipToOutline(true);
            } else {
                icon.setImageDrawable(DashboardArtwork.icon(context, tab.icon, color));
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }
            int iconSize = tab.artwork != 0 ? 23 : tab.showLabel ? 21 : 15;
            button.addView(icon, new LinearLayout.LayoutParams(dp(context, iconSize), dp(context, iconSize)));
            if (tab.showLabel) {
                TextView label = new TextView(context);
                label.setSingleLine(true);
                label.setEllipsize(TextUtils.TruncateAt.END);
                label.setTextSize(9);
                label.setIncludeFontPadding(false);
                label.setTextColor(color);
                label.setGravity(Gravity.CENTER);
                label.setText(tab.label);
                label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                LinearLayout.LayoutParams labelLayout = new LinearLayout.LayoutParams(-1, -2);
                labelLayout.topMargin = dp(context, 3);
                button.addView(label, labelLayout);
            }
            LinearLayout.LayoutParams size = tab.showLabel
                    ? new LinearLayout.LayoutParams(0, dp(context, BUTTON_HEIGHT), 1)
                    : new LinearLayout.LayoutParams(dp(context, 27), dp(context, BUTTON_HEIGHT));
            bar.addView(button, size);
        }
        FrameLayout dock = new FrameLayout(context);
        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(-1, barHeight(context));
        position.setMargins(dp(context, 13), dp(context, TOP_MARGIN),
                dp(context, 13), dp(context, BOTTOM_MARGIN));
        View surface = backdrop == null ? bar : overContent(context, backdrop, bar);
        surface.setElevation(dp(context, 3));
        dock.addView(surface, position);
        return dock;
    }

    private static View overContent(Context context, View backdrop, View bar) {
        FrameLayout surface = new FrameLayout(context);
        GradientDrawable outline = new GradientDrawable();
        outline.setColor(Color.TRANSPARENT);
        outline.setCornerRadius(dp(context, RADIUS));
        surface.setBackground(outline);
        surface.setClipToOutline(true);

        surface.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));
        surface.addView(bar, new FrameLayout.LayoutParams(-1, -1));
        return surface;
    }

    private static RippleDrawable background(Context context) {
        GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(dp(context, 15));
        mask.setColor(Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(0x3099d6e8), null, mask);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private MainTabs() {}
}
