package dev.enodia.spaces.demo;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class DemoSharePreview {
    private static final int DEFAULT_ACCENT = 0xff99d6e8;
    private static final int TEXT = 0xffe8ecee;

    private DemoSharePreview() {}

    static Dialog create(Context context, int title, Runnable copyLink) {
        return create(context, title, DEFAULT_ACCENT, copyLink);
    }

    static Dialog create(Context context, int title, int accent, Runnable copyLink) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        Configuration viewport = context.getResources().getConfiguration();
        int width = Math.min(320, viewport.screenWidthDp - 24);

        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(context, 14), dp(context, 9), dp(context, 14), dp(context, 14));
        body.addView(header(context, title, dialog), new LinearLayout.LayoutParams(-1, -2));

        ImageView code = new ImageView(context);
        code.setImageResource(R.drawable.identity_profile_share_qr);
        code.setBackground(round(context, Color.WHITE, 17));
        code.setClipToOutline(true);
        code.setScaleType(ImageView.ScaleType.FIT_CENTER);
        code.setContentDescription(context.getString(R.string.identity_profile_share_qr));
        int size = dp(context, Math.min(178, Math.min(width - 40, Math.max(96, viewport.screenHeightDp - 144))));
        LinearLayout.LayoutParams codeSize = new LinearLayout.LayoutParams(size, size);
        codeSize.topMargin = dp(context, 6);
        body.addView(code, codeSize);

        LinearLayout actions = new LinearLayout(context);
        int actionHeight = dp(context, 44);
        LinearLayout.LayoutParams telegramSize = new LinearLayout.LayoutParams(0, actionHeight, 1f);
        telegramSize.setMarginEnd(dp(context, 7));
        actions.addView(action(context, R.string.identity_profile_share_telegram,
                dev.enodia.spaces.ui.R.drawable.dashboard_icon_send, accent, null), telegramSize);
        Button link = action(context, R.string.identity_profile_share_link, R.drawable.space_ui_link, accent, copyLink);
        if (copyLink != null) {
            link.setContentDescription(context.getString(R.string.spaces_copy));
        }
        actions.addView(link, new LinearLayout.LayoutParams(0, actionHeight, 1f));
        LinearLayout.LayoutParams actionSize = new LinearLayout.LayoutParams(dp(context, Math.min(238, width - 28)), -2);
        actionSize.topMargin = dp(context, 9);
        body.addView(actions, actionSize);

        ScrollView panel = new ScrollView(context);
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xf3282c30, 0xf21b1e22, 0xf21b1e22});
        glass.setCornerRadius(dp(context, 20));
        panel.setBackground(glass);
        panel.setClipToOutline(true);
        panel.setVerticalScrollBarEnabled(false);
        panel.addView(body, new ScrollView.LayoutParams(-1, -2));
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setGravity(Gravity.CENTER);
        window.setDimAmount(0.25f);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setLayout(dp(context, width), -2);
        return dialog;
    }

    private static LinearLayout header(Context context, int title, Dialog dialog) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = new TextView(context);
        heading.setText(title);
        heading.setTextColor(TEXT);
        heading.setTextSize(16);
        heading.setTypeface(context.getResources().getFont(R.font.manrope));
        heading.setFontVariationSettings("'wght' 700");
        heading.setIncludeFontPadding(false);
        row.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageButton close = new ImageButton(context);
        close.setImageResource(dev.enodia.spaces.ui.R.drawable.concept_popup_close);
        close.setImageTintList(ColorStateList.valueOf(0xffb9c3c9));
        close.setScaleType(ImageView.ScaleType.FIT_CENTER);
        close.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        close.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22ffffff),
                round(context, 0x10e0ebf0, 22), null));
        close.setContentDescription(context.getString(R.string.close));
        close.setOnClickListener(view -> dialog.dismiss());
        row.addView(close, new LinearLayout.LayoutParams(dp(context, 40), dp(context, 40)));
        return row;
    }

    private static Button action(Context context, int label, int artwork, int accent, Runnable operation) {
        Button button = new Button(context);
        button.setText(label);
        button.setTextColor(accent);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setLetterSpacing(0);
        button.setTypeface(context.getResources().getFont(R.font.manrope));
        button.setFontVariationSettings("'wght' 650");
        button.setIncludeFontPadding(false);
        button.setStateListAnimator(null);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(context, 10), 0, dp(context, 10), 0);
        GradientDrawable surface = round(context, 0x8322262a, 11);
        surface.setStroke(dp(context, 1), 0x24e0ebf0);
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28ffffff), surface, null));
        Drawable icon = context.getDrawable(artwork).mutate();
        icon.setTint(accent);
        icon.setBounds(0, 0, dp(context, 16), dp(context, 16));
        button.setCompoundDrawablesRelative(icon, null, null, null);
        button.setCompoundDrawablePadding(dp(context, 4));
        button.setEnabled(operation != null);
        if (operation != null) {
            button.setOnClickListener(view -> operation.run());
        }
        return button;
    }

    private static GradientDrawable round(Context context, int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, radius));
        return shape;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
