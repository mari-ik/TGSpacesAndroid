package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.function.Consumer;

import static dev.enodia.spaces.demo.ProfilePalette.ACCENT_STRONG;
import static dev.enodia.spaces.demo.ProfilePalette.PRIMARY;
import static dev.enodia.spaces.demo.ProfilePalette.PROFILE_GLASS;
import static dev.enodia.spaces.demo.ProfilePalette.SECONDARY;
import static dev.enodia.spaces.demo.ProfilePalette.blend;

final class ProfileWidgets {
    private final Context context;
    final ProfilePalette palette;

    ProfileWidgets(Context context, ProfilePalette palette) {
        this.context = context;
        this.palette = palette;
    }

    LinearLayout card(int title, String description) {
        LinearLayout card = column();
        card.setBackground(panel(palette.tinted ? PROFILE_GLASS : palette.surface, 16));
        card.setPadding(dp(13), dp(12), dp(13), dp(12));
        if (title != 0) {
            card.addView(text(label(title), 16, palette.icon, true), full());
        }
        if (!description.isEmpty()) {
            card.addView(text(description, 14, SECONDARY, false), spaced(title == 0 ? 0 : 6, 0));
        }
        return card;
    }

    ImageButton iconButton(String glyph, int label, Runnable action) {
        ImageButton view = new ImageButton(context);
        view.setImageDrawable(glyph(glyph, palette.icon));
        view.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        view.setBackground(clickable(palette.surface, 14));
        view.setContentDescription(label(label));
        view.setOnClickListener(clicked -> action.run());
        return view;
    }

    ImageView icon(String name, int color) {
        ImageView image = new ImageView(context);
        image.setImageDrawable(glyph(name, color));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    Drawable glyph(String name, int color) {
        Drawable drawable = artwork("identity_ic_" + name);
        if (drawable != null) {
            drawable.mutate().setTint(color);
        }
        return drawable;
    }

    Drawable artwork(String key) {
        return IdentityData.drawable(context, key);
    }

    Button button(int text, boolean primary, Runnable action) {
        return button(label(text), primary, action);
    }

    Button button(String text, boolean primary, Runnable action) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setText(text);
        button.setTextSize(14);
        button.setMinHeight(dp(42));
        button.setPadding(dp(12), dp(3), dp(12), dp(3));
        button.setTextColor(primary ? 0xff102226 : palette.accent);
        button.setBackground(clickable(primary ? palette.accent : Color.TRANSPARENT, 13));
        button.setOnClickListener(view -> action.run());
        return button;
    }

    CheckBox privacyCheck(String label, boolean value) {
        CheckBox box = new CheckBox(context);
        box.setText(label);
        box.setChecked(value);
        stylePrivacyToggle(box);
        return box;
    }

    void stylePrivacyToggle(CompoundButton option) {
        option.setMinHeight(dp(40));
        option.setTextSize(14);
        option.setTextColor(PRIMARY);
        option.setIncludeFontPadding(false);
        option.setButtonTintList(new ColorStateList(new int[][] {
                {android.R.attr.state_checked}, {}
        }, new int[] {palette.accent, SECONDARY}));
        option.setBackground(clickable(Color.TRANSPARENT, 12));
    }

    TextView center(String value, int size, int color) {
        TextView view = text(value, size, color, false);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    TextView text(String value, int size, int color, boolean strong) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (strong) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    String label(int id, Object... args) {
        return args.length == 0 ? context.getString(id) : context.getString(id, args);
    }

    LinearLayout column() {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    LinearLayout horizontal() {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    LinearLayout.LayoutParams full() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    LinearLayout.LayoutParams fit() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    LinearLayout.LayoutParams spaced(int top, int bottom) {
        LinearLayout.LayoutParams parameters = full();
        parameters.topMargin = dp(top);
        parameters.bottomMargin = dp(bottom);
        return parameters;
    }

    LinearLayout.LayoutParams square(int side) {
        return new LinearLayout.LayoutParams(dp(side), dp(side));
    }

    GradientDrawable panel(int color, int corner) {
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(corner));
        background.setColor(color);
        return background;
    }

    GradientDrawable panel(GradientDrawable.Orientation direction, int[] colors, int corner) {
        GradientDrawable background = new GradientDrawable(direction, colors);
        background.setCornerRadius(dp(corner));
        return background;
    }

    Drawable clickable(int color, int corner) {
        return clickable(panel(color, corner), corner);
    }

    Drawable clickable(Drawable fill, int corner) {
        int ripple = (palette.accent & 0x00ffffff) | 0x25000000;
        return new RippleDrawable(ColorStateList.valueOf(ripple), fill, panel(Color.WHITE, corner));
    }

    Drawable primaryAction() {
        if (!palette.tinted) {
            return clickable(ACCENT_STRONG, 24);
        }
        return clickable(panel(GradientDrawable.Orientation.TL_BR, new int[]{
                blend(0xff151b22, palette.accent, .49f), blend(0xff151b22, palette.accent, .32f)
        }, 24), 24);
    }

    int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    EditText styledProfileField(LinearLayout parent, int caption, String value, int limit, boolean multiline) {
        EditText input = field(parent, caption, value, limit, multiline);
        input.setBackground(panel(palette.surface, 13));
        input.setTextSize(14);
        input.setPadding(dp(11), dp(8), dp(11), dp(8));
        input.setMinHeight(dp(multiline ? 66 : 40));
        input.setGravity(Gravity.START | (multiline ? Gravity.TOP : Gravity.CENTER_VERTICAL));
        return input;
    }

    EditText field(LinearLayout group, int caption, String value, int max, boolean multiline) {
        group.addView(text(label(caption), 13, SECONDARY, false), spaced(9, 0));
        EditText field = new EditText(context);
        field.setTextColor(PRIMARY);
        field.setTextSize(16);
        field.setText(value);
        field.setContentDescription(label(caption));
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | (multiline ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        group.addView(field, full());
        return field;
    }

    void watchField(EditText view, Consumer<String> edited) {
        view.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                edited.accept(text.toString());
            }
            @Override public void afterTextChanged(Editable text) { }
        });
    }

    View dialogBody(LinearLayout body) {
        body.setPadding(dp(20), 0, dp(20), dp(12));
        ScrollView scroll = new ScrollView(context);
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        return scroll;
    }

    void addProfileChips(LinearLayout panel, List<String> values) {
        for (int index = 0; index < values.size(); index += 2) {
            LinearLayout row = horizontal();
            for (int item = index; item < Math.min(index + 2, values.size()); item++) {
                TextView chip = text(values.get(item), 12, palette.icon, false);
                chip.setPadding(dp(9), dp(5), dp(9), dp(5));
                chip.setMaxWidth(dp(156));
                chip.setBackground(panel(blend(palette.surface, palette.accent, .10f), 13));
                LinearLayout.LayoutParams position = fit();
                position.setMarginEnd(dp(5));
                row.addView(chip, position);
            }
            panel.addView(row, spaced(6, 0));
        }
    }

}
