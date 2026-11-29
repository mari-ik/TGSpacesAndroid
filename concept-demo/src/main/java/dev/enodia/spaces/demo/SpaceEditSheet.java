package dev.enodia.spaces.demo;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.Consumer;

import dev.enodia.spaces.ui.style.ConceptTypography;

/** Editors for the owner-only settings of a local demo space. */
final class SpaceEditSheet {
    private static final int TEXT = 0xffebeef0;
    private static final int MUTED = 0xffa4acb1;
    private static final int ACCENT = 0xff99d6e8;
    enum Palette {
        TURQUOISE(R.string.spaces_palette_turquoise, 0xff85d5da, 0xff327f88, 0xff15383e, 0xff204c56),
        LAVENDER(R.string.spaces_palette_lavender, 0xffbda0f4, 0xff8060b8, 0xff342147, 0xff43275e),
        ICE(R.string.spaces_palette_ice, 0xff8dc9ed, 0xff3b789f, 0xff143544, 0xff174254),
        OCEAN(R.string.spaces_palette_ocean, 0xff95baff, 0xff496fae, 0xff172f52, 0xff203d64),
        SAGE(R.string.spaces_palette_sage, 0xff91cdb7, 0xff43856d, 0xff1b3b30, 0xff244b3b),
        DAWN(R.string.spaces_palette_dawn, 0xfff1a7b8, 0xffa65970, 0xff472434, 0xff5b2d41),
        SAND(R.string.spaces_palette_sand, 0xffddc397, 0xff907047, 0xff3e3223, 0xff54412b);

        final int label;
        final int accent;
        final int strong;
        final int start;
        final int end;

        Palette(int label, int accent, int strong, int start, int end) {
            this.label = label;
            this.accent = accent;
            this.strong = strong;
            this.start = start;
            this.end = end;
        }
    }

    private final Context context;
    private final SpaceData.Space space;
    private final SpaceSession session;
    private final Runnable redraw;
    private final Typeface family;
    private Dialog dialog;
    private LinearLayout fields;

    SpaceEditSheet(Context context, SpaceData.Space space, SpaceSession session, Runnable redraw) {
        this.context = context;
        this.space = space;
        this.session = session;
        this.redraw = redraw;
        family = ConceptTypography.family(context);
    }

    void settings() {
        prepare(R.string.spaces_settings);
        EditText name = field(R.string.spaces_edit_name, space.name, 80, 1);
        EditText description = field(R.string.spaces_edit_description, space.description, 160, 1);
        EditText about = field(R.string.spaces_about, space.about, 3000, 3);
        fields.addView(label(get(R.string.spaces_edit_access), 12, MUTED, 550));
        boolean[] isPublic = {space.isPublic};
        segments(R.string.spaces_edit_private, R.string.spaces_edit_public, isPublic, 8);
        addSave(() -> {
            String title = name.getText().toString().trim();
            if (title.isEmpty()) {
                name.setError(get(R.string.spaces_edit_name_required));
                name.requestFocus();
                return;
            }
            session.editSpace(space, title, description.getText().toString().trim(),
                    about.getText().toString().trim(), isPublic[0]);
            finish();
        });
        show();
    }

    void appearance() {
        prepare(R.string.spaces_edit_appearance);
        Palette[] selected = {session.detail(space).palette};
        boolean[] pattern = {space.headerPattern};
        TextView preview = label(space.name + "\n" + space.description, 14, TEXT, 600);
        inset(preview, 13, 13);
        preview.setBackground(preview(selected[0]));
        add(fields, preview, 0);
        add(fields, label(get(R.string.spaces_edit_palette), 12, MUTED, 550), 13);
        Palette[] choices = Palette.values();
        TextView[] options = new TextView[choices.length];
        for (int i = 0; i < options.length;) {
            LinearLayout line = new LinearLayout(context);
            for (int column = 0; column < 3; column++) {
                LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, dp(39), 1);
                position.setMarginEnd(dp(column == 2 ? 0 : 5));
                if (i == options.length) {
                    line.addView(new View(context), position);
                    continue;
                }
                Palette choice = choices[i];
                TextView option = label(get(choice.label), 11, choice.accent, 600);
                option.setGravity(Gravity.CENTER);
                option.setBackground(panel(0xff24292e, 10, choice.accent));
                option.setSelected(samePalette(selected[0], choice));
                option.setAlpha(option.isSelected() ? 1f : .70f);
                options[i++] = option;
                line.addView(option, position);
                option.setOnClickListener(clicked -> {
                    selected[0] = choice;
                    for (TextView item : options) {
                        item.setSelected(item == clicked);
                        item.setAlpha(item == clicked ? 1f : .70f);
                    }
                    preview.setBackground(preview(choice));
                });
            }
            add(fields, line, 6);
        }
        add(fields, label(get(R.string.spaces_edit_header), 12, MUTED, 550), 14);
        segments(R.string.spaces_edit_plain, R.string.spaces_edit_pattern, pattern, 7);
        addSave(() -> {
            session.editTheme(space, selected[0], pattern[0]);
            finish();
        });
        show();
    }

    void card(Consumer<Consumer<Bitmap>> selectMedia) {
        prepare(R.string.spaces_edit_card);
        Bitmap[] artwork = {space.logoImage, space.cardImage};
        LinearLayout identity = new LinearLayout(context);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logoPreview = new ImageView(context);
        logoPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logoPreview.setBackground(panel(0xff22292e, 12, 0));
        logoPreview.setClipToOutline(true);
        if (artwork[0] != null) {
            logoPreview.setImageBitmap(artwork[0]);
        } else {
            int logoResource = DemoResources.drawable(space.logo);
            if (logoResource != 0) {
                logoPreview.setImageResource(logoResource);
            }
        }
        LinearLayout.LayoutParams logoPosition = new LinearLayout.LayoutParams(dp(44), dp(44));
        logoPosition.setMarginEnd(dp(9));
        identity.addView(logoPreview, logoPosition);
        identity.addView(label(space.name, 14, TEXT, 650), new LinearLayout.LayoutParams(0, -2, 1));
        add(fields, identity, 0);
        ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(panel(0xff22292e, 14, 0));
        image.setClipToOutline(true);
        image.setContentDescription(get(R.string.spaces_edit_preview));
        image.setImageBitmap(artwork[1]);
        image.setVisibility(artwork[1] == null ? View.GONE : View.VISIBLE);
        LinearLayout.LayoutParams imagePosition = new LinearLayout.LayoutParams(-1, dp(100));
        imagePosition.topMargin = dp(8);
        fields.addView(image, imagePosition);
        CheckBox remove = new CheckBox(context);
        add(fields, button(R.string.spaces_edit_logo, false, () -> selectMedia.accept(logo -> {
            if (dialog.isShowing()) {
                artwork[0] = logo;
                logoPreview.setImageBitmap(logo);
            }
        })), 8);
        add(fields, button(R.string.spaces_edit_cover, false, () -> selectMedia.accept(cover -> {
            if (dialog.isShowing()) {
                artwork[1] = cover;
                remove.setChecked(false);
                image.setImageBitmap(cover);
                image.setVisibility(View.VISIBLE);
            }
        })), 6);
        remove.setText(R.string.spaces_edit_clear_cover);
        remove.setTextColor(MUTED);
        remove.setButtonTintList(ColorStateList.valueOf(ACCENT));
        remove.setTextSize(12);
        remove.setTypeface(ConceptTypography.weight(family, 500));
        remove.setOnCheckedChangeListener((button, checked) ->
                image.setVisibility(checked || artwork[1] == null ? View.GONE : View.VISIBLE));
        fields.addView(remove);
        addSave(() -> {
            session.editArtwork(space, artwork[0], remove.isChecked() ? null : artwork[1]);
            finish();
        });
        show();
    }

    private void prepare(int title) {
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout surface = column();
        surface.setPadding(dp(16), dp(10), dp(16), dp(9));
        surface.setBackground(panel(0xff1b2024, 22, 0x33879098));
        surface.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 28) {
            surface.setAccessibilityPaneTitle(get(title));
        }
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label(get(title), 16, TEXT, 650), new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton close = new ImageButton(context);
        close.setImageResource(dev.enodia.spaces.ui.R.drawable.concept_popup_close);
        close.setImageTintList(ColorStateList.valueOf(MUTED));
        close.setContentDescription(get(R.string.close));
        close.setBackground(panel(0x29bdc9ce, 18, 0));
        close.setOnClickListener(clicked -> dialog.dismiss());
        header.addView(close, new LinearLayout.LayoutParams(dp(34), dp(34)));
        surface.addView(header);

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        fields = column();
        fields.setPadding(0, dp(13), 0, dp(7));
        scroll.addView(fields, new ScrollView.LayoutParams(-1, -2));
        surface.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1));
        dialog.setContentView(surface, new FrameLayout.LayoutParams(-1, -2));
        surface.requestFocus();
    }

    private void show() {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setDimAmount(.34f);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        dialog.show();
        if (window != null) {
            int available = context.getResources().getDisplayMetrics().widthPixels;
            window.setLayout(Math.min(available - dp(20), dp(480)), -2);
        }
    }

    private void finish() {
        dialog.dismiss();
        redraw.run();
    }

    private EditText field(int heading, String value, int length, int lines) {
        String caption = get(heading);
        add(fields, label(caption, 12, MUTED, 550), 4);
        EditText input = new EditText(context);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | (lines > 1 ? android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                : android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        input.setContentDescription(caption);
        input.setText(value);
        input.setTextColor(TEXT);
        input.setHint(caption);
        input.setHintTextColor(MUTED);
        input.setTextSize(13);
        input.setTypeface(ConceptTypography.weight(family, 480));
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(length)});
        input.setLines(lines);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setBackground(panel(0xff242a2f, 12, 0x28596670));
        inset(input, 11, 10);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        position.topMargin = dp(4);
        position.bottomMargin = dp(10);
        fields.addView(input, position);
        return input;
    }

    private void segments(int first, int second, boolean[] selected, int margin) {
        LinearLayout group = new LinearLayout(context);
        group.setBackground(panel(0xff21272b, 12, 0));
        inset(group, 3, 3);
        TextView[] options = {label(get(first), 12, MUTED, 550), label(get(second), 12, MUTED, 550)};
        Runnable render = () -> {
            for (int i = 0; i < options.length; i++) {
                boolean active = selected[0] == (i == 1);
                options[i].setSelected(active);
                options[i].setTextColor(active ? ACCENT : MUTED);
                options[i].setBackground(panel(active ? 0x2b99d6e8 : Color.TRANSPARENT, 9, 0));
            }
        };
        for (int i = 0; i < options.length; i++) {
            boolean secondChoice = i == 1;
            TextView option = options[i];
            option.setGravity(Gravity.CENTER);
            option.setOnClickListener(clicked -> {
                selected[0] = secondChoice;
                render.run();
            });
            group.addView(option, new LinearLayout.LayoutParams(0, dp(36), 1));
        }
        render.run();
        add(fields, group, margin);
    }

    private boolean samePalette(Palette selected, Palette choice) {
        return selected == null ? space.accent == choice.accent : selected == choice;
    }

    private GradientDrawable preview(Palette selected) {
        GradientDrawable result = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                selected == null ? new int[] {space.gradientStart, space.gradientEnd}
                        : new int[] {selected.start, selected.strong, selected.end});
        result.setCornerRadius(dp(14));
        return result;
    }

    private void addSave(Runnable commit) {
        add(fields, button(R.string.spaces_visibility_save, true, commit), 12);
    }

    private TextView button(int caption, boolean primary, Runnable click) {
        TextView view = label(get(caption), 13, primary ? Color.WHITE : ACCENT, 600);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(42));
        view.setBackground(panel(primary ? 0xff398394 : 0xff282f35, 13, 0x2f7ea2ae));
        view.setOnClickListener(clicked -> click.run());
        return view;
    }

    private void add(LinearLayout parent, View view, int margin) {
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        position.topMargin = dp(margin);
        parent.addView(view, position);
    }

    private TextView label(String copy, int size, int color, int weight) {
        TextView view = new TextView(context);
        view.setText(copy);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        view.setTypeface(ConceptTypography.weight(family, weight));
        return view;
    }

    private GradientDrawable panel(int fill, int corners, int border) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill);
        result.setCornerRadius(dp(corners));
        if (border != 0) {
            result.setStroke(dp(1), border);
        }
        return result;
    }

    private void inset(View target, int horizontal, int vertical) {
        target.setPadding(dp(horizontal), dp(vertical), dp(horizontal), dp(vertical));
    }

    private LinearLayout column() {
        LinearLayout result = new LinearLayout(context);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    private int dp(int units) {
        return Math.round(units * context.getResources().getDisplayMetrics().density);
    }

    private String get(int id) {
        return context.getString(id);
    }
}
