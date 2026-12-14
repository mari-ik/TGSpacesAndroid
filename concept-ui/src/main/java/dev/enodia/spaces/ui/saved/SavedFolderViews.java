package dev.enodia.spaces.ui.saved;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.enodia.spaces.ui.style.ConceptTypography;

public final class SavedFolderViews {
    private SavedFolderViews() {}

    public static View tile(Context context, String title, String count, View mark, int fill,
                            int text, int muted, int accent, boolean selected, Drawable more,
                            Drawable check, Runnable open, Runnable edit) {
        FrameLayout cell = new FrameLayout(context);
        cell.setSelected(selected);
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(fill);
        panel.setCornerRadius(dp(context, 18));
        cell.setBackground(new RippleDrawable(ColorStateList.valueOf((accent & 0x00ffffff) | 0x20000000), panel, null));
        cell.setContentDescription(title);
        cell.setFocusable(true);
        if (open != null) cell.setOnClickListener(view -> open.run());
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(context, 11), dp(context, 12), dp(context, 11), dp(context, 11));
        content.setMinimumHeight(dp(context, 108));
        content.addView(mark, new LinearLayout.LayoutParams(dp(context, 34), dp(context, 34)));
        TextView name = new TextView(context);
        name.setText(title);
        name.setTextSize(13);
        name.setTypeface(ConceptTypography.weight(ConceptTypography.family(context), 650));
        name.setIncludeFontPadding(false);
        name.setTextColor(text);
        name.setMaxLines(2);
        LinearLayout.LayoutParams caption = new LinearLayout.LayoutParams(-1, -2);
        caption.topMargin = dp(context, 9);
        content.addView(name, caption);
        if (count != null && !count.isEmpty()) {
            TextView counter = new TextView(context);
            counter.setText(count);
            counter.setTextSize(10);
            counter.setTypeface(ConceptTypography.weight(ConceptTypography.family(context), 500));
            counter.setIncludeFontPadding(false);
            counter.setTextColor(muted);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
            size.topMargin = dp(context, 3);
            content.addView(counter, size);
        }
        content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        cell.addView(content, new FrameLayout.LayoutParams(-1, -2));
        if (edit != null && more != null) {
            ImageView action = new ImageView(context);
            action.setImageDrawable(more);
            action.setScaleType(ImageView.ScaleType.CENTER);
            action.setContentDescription(title);
            action.setOnClickListener(view -> edit.run());
            FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(dp(context, 44), dp(context, 44), Gravity.TOP | Gravity.END);
            position.setMarginEnd(dp(context, 2));
            position.topMargin = dp(context, 3);
            cell.addView(action, position);
        }
        if (selected && check != null) {
            ImageView badge = new ImageView(context);
            badge.setImageDrawable(check);
            FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(dp(context, 17), dp(context, 17), Gravity.TOP | Gravity.END);
            position.topMargin = dp(context, 11);
            position.setMarginEnd(dp(context, 42));
            cell.addView(badge, position);
        }
        return cell;
    }

    private static int dp(Context context, int value) { return Math.round(context.getResources().getDisplayMetrics().density * value); }
}
