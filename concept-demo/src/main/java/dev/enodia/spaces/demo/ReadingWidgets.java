package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputFilter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.BiFunction;

import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

final class ReadingWidgets {
    static final int LIBRARY_BACKGROUND = 0xff111315;
    static final int LIBRARY_SURFACE = 0xff161a1c;
    static final int LIBRARY_ACCENT = 0xff99d6e8;
    static final int PRIMARY = 0xfff3f5f8;
    static final int SECONDARY = 0xffa7afbb;
    static final int PANEL = 0xff22262e;
    static final int BLUE = 0xff8bceee;

    private final Context context;
    private final BiFunction<String, String, IdentityPresentation> identities;

    ReadingWidgets(Context context,
                   BiFunction<String, String, IdentityPresentation> identities) {
        this.context = context;
        this.identities = identities;
    }

    TextView liveLabel(String copy, int size, int color, int weight) {
        TextView label = text(copy, size, color, false);
        LiveMetrics.style(label, size, weight);
        return label;
    }

    GradientDrawable liveShape(int color, int referenceRadius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(livePx(referenceRadius));
        return shape;
    }

    Drawable liveTouch(int color, int referenceRadius) {
        return new RippleDrawable(ColorStateList.valueOf(0x2599d6e8), liveShape(color, referenceRadius), null);
    }

    int livePx(float reference) {
        return LiveMetrics.pixels(context, reference);
    }

    ImageView libraryGlyph(int resource, int color) {
        ImageView image = new ImageView(context);
        image.setImageResource(resource);
        if (color != 0) {
            image.setColorFilter(color);
        }
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    Drawable libraryTouch(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x2599d6e8), libraryShape(color, radius), null);
    }

    GradientDrawable libraryShape(int color, int radius) {
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(color);
        surface.setCornerRadius(dp(radius));
        return surface;
    }

    View sourceAvatar(String kind, String id, String name, int size) {
        IdentityPresentation identity = id.isEmpty() ? null : identities.apply(kind, id);
        if (identity == null) {
            identity = new IdentityPresentation(name, "", "", "", "", 0xff37617a);
        }
        return IdentityMark.avatar(context, identity, this::drawable, size);
    }

    String number(int count) {
        return NumberFormat.getIntegerInstance(locale()).format(count);
    }

    Locale locale() {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    Drawable drawable(String key) {
        int id = key.isEmpty() ? 0 : DemoResources.drawable(key);
        return id == 0 ? null : context.getDrawable(id);
    }

    EditText input(int hint, int limit) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setTextColor(PRIMARY);
        input.setHintTextColor(SECONDARY);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return input;
    }

    Button button(String title, Runnable action) {
        return button(title, view -> action.run());
    }

    Button button(String title, View.OnClickListener action) {
        Button button = new Button(context);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextColor(BLUE);
        button.setBackground(surface());
        button.setOnClickListener(action);
        return button;
    }

    GradientDrawable surface() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(PANEL);
        drawable.setCornerRadius(dp(14));
        return drawable;
    }

    TextView text(String title, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(title);
        view.setTextColor(color);
        view.setTextSize(size);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    String get(int id, Object... args) {
        return args.length == 0 ? context.getString(id) : context.getString(id, args);
    }

    int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

}
