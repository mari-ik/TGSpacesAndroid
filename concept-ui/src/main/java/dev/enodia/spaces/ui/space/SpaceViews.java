package dev.enodia.spaces.ui.space;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.Layout;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

import dev.enodia.spaces.ui.gifts.GiftArtworkView;
import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

/** Native building blocks for space and directory screens. Navigation and policies belong to the host. */
public final class SpaceViews {
    private final int TEXT;
    private final int MUTED;
    private final int SURFACE;
    private final int PRESSED;

    private final int HUB_TEXT;
    private final int HUB_MUTED;
    private final int HUB_SURFACE;
    private final int HUB_GLASS;
    private final int HUB_RAISED;

    private final Context context;
    private final int background;
    private final int accent;
    private final Typeface typography;

    public SpaceViews(Context context, int background, int accent) {
        this(context, background, accent, null);
    }

    public static final class Palette {
        public final int text, muted, surface, raised, glass, pressed;

        public Palette(int text, int muted, int surface, int raised, int glass, int pressed) {
            this.text = text;
            this.muted = muted;
            this.surface = surface;
            this.raised = raised;
            this.glass = glass;
            this.pressed = pressed;
        }
    }

    public SpaceViews(Context context, int background, int accent, Typeface typography) {
        this(context, background, accent, typography, null);
    }

    public SpaceViews(Context context, int background, int accent, Typeface typography, Palette palette) {
        this.context = context;
        this.background = background;
        this.accent = accent;
        this.typography = typography;
        TEXT = palette == null ? 0xfff1f3f7 : palette.text;
        MUTED = palette == null ? 0xffa9b1c2 : palette.muted;
        SURFACE = palette == null ? 0xff232830 : palette.surface;
        PRESSED = palette == null ? 0x30ffffff : palette.pressed;
        HUB_TEXT = palette == null ? 0xffe8ecee : palette.text;
        HUB_MUTED = palette == null ? 0xffa4acb1 : palette.muted;
        HUB_SURFACE = palette == null ? 0xff1b1e22 : palette.surface;
        HUB_GLASS = palette == null ? 0x851b1e22 : palette.glass;
        HUB_RAISED = palette == null ? 0xff282c31 : palette.raised;
    }

    public final class Screen {
        public final LinearLayout root;
        public final LinearLayout body;
        private final ScrollView scroll;

        private Screen(String title, String backLabel, Runnable back, String menuLabel,
                       Consumer<View> menu, int brand, int more, View communicationHeader) {
            root = column();
            root.setBackgroundColor(background);
            root.setFocusableInTouchMode(true);
            LinearLayout toolbar = line();
            if (communicationHeader != null) {
                toolbar.addView(communicationHeader, new LinearLayout.LayoutParams(-1, -2));
            } else if (brand != 0) {
                toolbar.setPadding(dp(12), 0, dp(12), 0);
                toolbar.setMinimumHeight(dp(52));
                LinearLayout leading = line();
                leading.setMinimumHeight(dp(52));
                leading.setFocusable(true);
                leading.setContentDescription(backLabel);
                leading.setOnClickListener(v -> back.run());
                ImageView mark = glyph(context.getDrawable(brand), 0);
                leading.addView(mark, new LinearLayout.LayoutParams(dp(23), dp(23)));
                LinearLayout labels = column();
                labels.addView(hubText("Telegram", 19, HUB_TEXT, 650));
                add(labels, hubText(title, 10, HUB_MUTED, 450), 1);
                LinearLayout.LayoutParams caption = new LinearLayout.LayoutParams(-2, -2);
                caption.setMarginStart(dp(6));
                leading.addView(labels, caption);
                toolbar.addView(leading, new LinearLayout.LayoutParams(0, -2, 1));
                if (menu != null) {
                    toolbar.addView(anchorButton(more, menuLabel, HUB_TEXT, menu),
                            new LinearLayout.LayoutParams(dp(42), dp(42)));
                }
            } else {
                Button backButton = button("‹", back);
                backButton.setContentDescription(backLabel);
                backButton.setTextSize(31);
                toolbar.addView(backButton, new LinearLayout.LayoutParams(dp(48), dp(52)));
                TextView heading = text(title, 18, TEXT, true);
                heading.setGravity(Gravity.CENTER_VERTICAL);
                heading.setMaxLines(1);
                heading.setEllipsize(TextUtils.TruncateAt.END);
                toolbar.addView(heading, new LinearLayout.LayoutParams(0, dp(52), 1));
                if (menu != null) {
                    Button menuButton = button("⋯", null);
                    menuButton.setOnClickListener(menu::accept);
                    menuButton.setTextSize(28);
                    menuButton.setContentDescription(menuLabel);
                    toolbar.addView(menuButton, new LinearLayout.LayoutParams(dp(48), dp(52)));
                }
            }
            root.addView(toolbar);
            if (brand != 0) {
                View divider = new View(context);
                divider.setBackgroundColor(0x19e8ecf0);
                root.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
            }
            scroll = new ScrollView(context);
            scroll.setFillViewport(true);
            scroll.setClipToPadding(false);
            body = column();
            int gutter = communicationHeader != null ? 14 : brand == 0 ? 16 : 13;
            int top = communicationHeader != null ? 8 : brand == 0 ? 6 : 14;
            body.setPadding(dp(gutter), dp(top), dp(gutter), dp(22));
            scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        }

        public void rememberScroll(int previous, IntConsumer store) {
            scroll.post(() -> {
                scroll.scrollTo(0, previous);
                scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> store.accept(y));
            });
        }
    }

    public Screen screen(String title, String backLabel, Runnable back, String menuLabel, Runnable menu) {
        return new Screen(title, backLabel, back, menuLabel, menu == null ? null : view -> menu.run(), 0, 0, null);
    }

    public Screen hubScreen(String title, String backLabel, Runnable back, String menuLabel,
                            Runnable menu, int brand, int more) {
        return anchoredHubScreen(title, backLabel, back, menuLabel, menu == null ? null : view -> menu.run(), brand, more);
    }

    public Screen anchoredHubScreen(String title, String backLabel, Runnable back, String menuLabel,
                                    Consumer<View> menu, int brand, int more) {
        return new Screen(title, backLabel, back, menuLabel, menu, brand, more, null);
    }

    public Screen directoryScreen(View communicationHeader) {
        return new Screen("", "", null, "", null, 0, 0, communicationHeader);
    }

    public Screen visibilityScreen(String title, String backLabel, int backIcon, Runnable back) {
        LinearLayout toolbar = line();
        toolbar.setMinimumHeight(dp(52));
        toolbar.setPadding(dp(14), dp(3), dp(14), dp(3));
        toolbar.addView(iconButton(backIcon, backLabel, HUB_TEXT, back), new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView label = hubText(title, 15, HUB_TEXT, 600);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, -2, 1f);
        position.setMarginStart(dp(10));
        toolbar.addView(label, position);
        return new Screen("", "", null, "", null, 0, 0, toolbar);
    }

    public View participantRow(IdentityPresentation participant, IdentityMark.Artwork artwork, String occupation,
                               String selfLabel, String role, int roleTint, boolean online, Runnable open) {
        boolean self = !selfLabel.isEmpty();
        int tint = roleTint == 0 ? accent : roleTint;
        LinearLayout row = line();
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(8), dp(7), dp(8), dp(7));
        row.setBackground(touch(self ? (accent & 0x00ffffff) | 0x20000000 : Color.TRANSPARENT, 12));
        FrameLayout mark = new FrameLayout(context);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        mark.addView(IdentityMark.avatar(context, participant.withGifts("", ""), artwork, 36),
                new FrameLayout.LayoutParams(dp(36), dp(36)));
        if (online) {
            View dot = new View(context);
            GradientDrawable edge = shape(0xff71dca5, 5);
            edge.setStroke(dp(1), background);
            dot.setBackground(edge);
            mark.addView(dot, new FrameLayout.LayoutParams(dp(8), dp(8), Gravity.END | Gravity.BOTTOM));
        }
        LinearLayout.LayoutParams portrait = new LinearLayout.LayoutParams(dp(36), dp(36));
        portrait.setMarginEnd(dp(9));
        row.addView(mark, portrait);

        LinearLayout copy = column();
        TextView title = hubText(participant.name, 13, HUB_TEXT, 600);
        if (self) {
            String caption = participant.name + "  " + selfLabel;
            android.text.SpannableString decorated = new android.text.SpannableString(caption);
            int start = caption.length() - selfLabel.length();
            decorated.setSpan(new android.text.style.ForegroundColorSpan(accent), start, caption.length(), 0);
            decorated.setSpan(new android.text.style.RelativeSizeSpan(.8f), start, caption.length(), 0);
            title.setText(decorated);
        }
        copy.addView(title);
        if (!occupation.isEmpty()) {
            add(copy, hubText(occupation, 10, HUB_MUTED, 450), 3);
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView badge = hubText(role, 10, tint, 550);
        badge.setPadding(dp(6), dp(4), dp(6), dp(4));
        badge.setBackground(shape((tint & 0x00ffffff) | 0x22000000, 7));
        LinearLayout.LayoutParams badgeSize = new LinearLayout.LayoutParams(-2, -2);
        badgeSize.setMarginStart(dp(7));
        row.addView(badge, badgeSize);
        row.setFocusable(true);
        row.setOnClickListener(view -> open.run());
        return row;
    }

    public LinearLayout visibilityPanel() {
        LinearLayout panel = column();
        panel.setPadding(dp(7), dp(4), dp(7), dp(5));
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xe2252a2e, 0xe21b1e22});
        glass.setCornerRadius(dp(16));
        glass.setStroke(dp(1), 0x15e8ecee);
        panel.setBackground(glass);
        return panel;
    }

    public View visibilityMode(String title, String detail, boolean selected, Runnable select) {
        LinearLayout row = visibilityRow();
        android.widget.RadioButton radio = new android.widget.RadioButton(context);
        configureVisibilityControl(radio, title, detail, selected);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(dp(32), dp(32));
        position.setMarginEnd(dp(5));
        row.addView(radio, position);
        row.addView(visibilityLabels(title, detail), new LinearLayout.LayoutParams(0, -2, 1f));
        radio.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                select.run();
            }
        });
        row.setOnClickListener(view -> radio.performClick());
        return row;
    }

    public View visibilityRoom(String title, String section, Drawable icon, Drawable kind,
                               boolean selected, Consumer<Boolean> change) {
        LinearLayout row = visibilityRow();
        FrameLayout mark = new FrameLayout(context);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        mark.setBackground(shape(blend(HUB_RAISED, accent, .09f), 8));
        mark.addView(glyph(icon, accent), new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER));
        ImageView badge = glyph(kind, HUB_MUTED);
        badge.setPadding(dp(2), dp(2), dp(2), dp(2));
        badge.setBackground(shape(HUB_SURFACE, 5));
        mark.addView(badge, new FrameLayout.LayoutParams(dp(12), dp(12), Gravity.END | Gravity.BOTTOM));
        LinearLayout.LayoutParams artwork = new LinearLayout.LayoutParams(dp(31), dp(31));
        artwork.setMarginEnd(dp(8));
        row.addView(mark, artwork);
        row.addView(visibilityLabels(title, section), new LinearLayout.LayoutParams(0, -2, 1f));

        android.widget.CheckBox check = new android.widget.CheckBox(context);
        configureVisibilityControl(check, title, section, selected);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(dp(24), dp(27));
        position.setMarginStart(dp(5));
        row.addView(check, position);
        check.setOnCheckedChangeListener((button, checked) -> change.accept(checked));
        row.setOnClickListener(view -> check.performClick());
        return row;
    }

    private LinearLayout visibilityRow() {
        LinearLayout row = line();
        row.setMinimumHeight(dp(46));
        row.setPadding(dp(3), dp(5), dp(3), dp(5));
        row.setBackground(touch(Color.TRANSPARENT, 10));
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return row;
    }

    private LinearLayout visibilityLabels(String title, String detail) {
        LinearLayout labels = column();
        labels.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        labels.addView(hubText(title, 12, HUB_TEXT, 600));
        TextView caption = hubText(detail, 10, HUB_MUTED, 450);
        caption.setLineSpacing(dp(1), 1f);
        add(labels, caption, 2);
        return labels;
    }

    private void configureVisibilityControl(android.widget.CompoundButton control, String title, String detail,
                                            boolean selected) {
        control.setPadding(0, 0, 0, 0);
        control.setMinWidth(0);
        control.setMinHeight(0);
        control.setBackgroundColor(Color.TRANSPARENT);
        control.setContentDescription(title + ". " + detail);
        control.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[0]},
                new int[]{accent, HUB_MUTED}));
        control.setChecked(selected);
    }

    public LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    public LinearLayout line() {
        LinearLayout layout = new LinearLayout(context);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    public LinearLayout chips(LinearLayout owner) {
        HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = line();
        scroll.addView(row, new HorizontalScrollView.LayoutParams(-2, -2));
        add(owner, scroll, 6);
        return row;
    }

    public void chip(LinearLayout row, String title, boolean selected, Runnable action) {
        Button chip = button(title, action);
        chip.setSelected(selected);
        chip.setTextColor(selected ? background : accent);
        chip.setBackground(touch(selected ? accent : SURFACE, 18));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(44));
        params.setMarginEnd(dp(6));
        row.addView(chip, params);
    }

    public LinearLayout hero(Drawable contours) {
        LinearLayout box = column();
        box.setPadding(dp(13), dp(13), dp(13), dp(10));
        GradientDrawable surface = shape(HUB_GLASS, 23);
        GradientDrawable light = new GradientDrawable();
        light.setColors(new int[] {(accent & 0x00ffffff) | 0x1c000000, Color.TRANSPARENT});
        light.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        light.setGradientRadius(dp(225));
        light.setGradientCenter(.90f, 0);
        light.setCornerRadius(dp(23));
        if (contours != null) {
            contours.setTint(accent);
            contours.setAlpha(12);
        }
        box.setBackground(new LayerDrawable(contours == null ? new Drawable[] {surface, light}
                : new Drawable[] {surface, light, contours}) {
            @Override public int getIntrinsicWidth() { return -1; }
            @Override public int getIntrinsicHeight() { return -1; }
            @Override public int getMinimumWidth() { return 0; }
            @Override public int getMinimumHeight() { return 0; }
        });
        box.setClipToOutline(true);
        box.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(23));
            }
        });
        return box;
    }

    public View heroMark(String name, Drawable photo, Drawable gift, int size) {
        FrameLayout frame = new FrameLayout(context);
        frame.setMinimumHeight(dp(size));
        frame.setClipChildren(false);
        if (photo == null) {
            TextView letter = text(name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1)),
                    34, accent, true);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(shape(HUB_RAISED, 22));
            frame.addView(letter, new FrameLayout.LayoutParams(-1, -1));
        } else {
            ImageView cover = image(photo);
            cover.setBackground(shape(HUB_RAISED, 22));
            if (size <= 80) {
                cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }
            frame.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        }
        if (gift != null) {
            ImageView overlay = glyph(gift, 0);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(43), dp(43), Gravity.START | Gravity.BOTTOM);
            params.setMarginStart(dp(-5));
            frame.addView(overlay, params);
        }
        frame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return frame;
    }

    public View heroName(String name, Drawable gift, int size) {
        LinearLayout row = line();
        TextView title = hubText(name, size, HUB_TEXT, 650);
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        if (gift != null) {
            row.addView(glyph(gift, 0), new LinearLayout.LayoutParams(dp(25), dp(25)));
        }
        return row;
    }

    public TextView heroCaption(String value) {
        TextView description = hubText(value, 11, HUB_MUTED, 450);
        description.setLineSpacing(dp(2), 1.12f);
        description.setMaxLines(2);
        description.setEllipsize(TextUtils.TruncateAt.END);
        return description;
    }

    public ImageButton iconButton(int resource, String label, int color, Runnable action) {
        return anchorButton(resource, label, color, view -> action.run());
    }

    public ImageButton anchorButton(int resource, String label, int color, Consumer<View> action) {
        ImageButton button = new ImageButton(context);
        button.setContentDescription(label);
        button.setImageResource(resource);
        button.setImageTintList(ColorStateList.valueOf(color));
        button.setBackground(touch(HUB_GLASS, 24));
        button.setPadding(dp(10), dp(10), dp(10), dp(10));
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        button.setOnClickListener(action::accept);
        return button;
    }

    public View meta(int resource, String label, String description, int size, int tint, Runnable action) {
        LinearLayout badge = line();
        badge.addView(glyph(context.getDrawable(resource), tint), new LinearLayout.LayoutParams(dp(size), dp(size)));
        TextView value = hubText(label, size >= 18 ? 12 : 10, tint, 500);
        value.setPaddingRelative(dp(4), 0, 0, 0);
        value.setMaxLines(2);
        badge.addView(value, new LinearLayout.LayoutParams(-2, -2));
        badge.setMinimumHeight(dp(22));
        badge.setContentDescription(description);
        if (action != null) {
            badge.setFocusable(true);
            badge.setOnClickListener(v -> action.run());
        }
        return badge;
    }

    public View communication(int resource, String label, int strong, Runnable action) {
        FrameLayout button = new FrameLayout(context);
        button.setMinimumHeight(dp(44));
        button.setBackground(touch(strong, 20));
        button.setPadding(dp(8), dp(6), dp(8), dp(6));

        TextView title = new CommunicationLabel(context);
        styleHubText(title, label, 12, Color.WHITE, 600);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        Drawable icon = context.getDrawable(resource).mutate();
        icon.setBounds(0, 0, dp(16), dp(16));
        icon.setTint(Color.WHITE);
        title.setCompoundDrawablesRelative(icon, null, null, null);
        title.setCompoundDrawablePadding(dp(5));
        button.addView(title, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        button.setContentDescription(label);
        button.setFocusable(true);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private static final class CommunicationLabel extends TextView {
        CommunicationLabel(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, heightSpec);
            Layout lines = getLayout();
            if (MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY || lines == null || lines.getLineCount() < 2) {
                return;
            }
            // A wrapped TextView can keep its full width limit even when its lines are shorter.
            float longest = 0;
            for (int line = 0; line < lines.getLineCount(); line++) {
                longest = Math.max(longest, lines.getLineMax(line));
            }
            int width = (int) Math.ceil(longest) + getCompoundPaddingLeft() + getCompoundPaddingRight();
            if (width < getMeasuredWidth()) {
                super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightSpec);
            }
        }
    }

    public int membershipFill() {
        return blend(HUB_SURFACE, accent, .12f);
    }

    public View control(int leading, String label, int trailing, int foreground, int fill, boolean compact,
                        Runnable action) {
        return anchoredControl(leading, label, trailing, foreground, fill, compact,
                action == null ? null : view -> action.run());
    }

    public View anchoredControl(int leading, String label, int trailing, int foreground, int fill, boolean compact,
                                Consumer<View> action) {
        LinearLayout button = line();
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(compact ? 6 : 10), dp(5), dp(compact ? 6 : 10), dp(5));
        button.setMinimumHeight(dp(44));
        button.setBackground(touch(fill, 24));
        if (leading != 0) {
            button.addView(glyph(context.getDrawable(leading), foreground),
                    new LinearLayout.LayoutParams(dp(compact ? 14 : 18), dp(compact ? 14 : 18)));
        }
        TextView title = hubText(label, compact ? 10 : 12, foreground, 600);
        title.setGravity(Gravity.CENTER);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPaddingRelative(leading == 0 ? 0 : dp(compact ? 4 : 7), 0, trailing == 0 ? 0 : dp(5), 0);
        button.addView(title, compact ? new LinearLayout.LayoutParams(0, -2, 1)
                : new LinearLayout.LayoutParams(-2, -2));
        if (trailing != 0) {
            button.addView(glyph(context.getDrawable(trailing), foreground),
                    new LinearLayout.LayoutParams(dp(13), dp(13)));
        }
        button.setContentDescription(label);
        button.setEnabled(action != null);
        if (action != null) {
            button.setFocusable(true);
            button.setOnClickListener(action::accept);
        }
        return button;
    }

    public LinearLayout tabStrip(LinearLayout owner) {
        LinearLayout tabs = line();
        tabs.setPadding(dp(6), dp(4), dp(6), dp(4));
        tabs.setBackground(shape(HUB_GLASS, 28));
        add(owner, tabs, 12);
        return tabs;
    }

    public void tab(LinearLayout row, int resource, String label, boolean selected, Runnable action) {
        LinearLayout tab = column();
        int foreground = selected ? accent : HUB_MUTED;
        tab.setGravity(Gravity.CENTER);
        tab.setMinimumHeight(dp(50));
        tab.setPadding(0, dp(5), 0, dp(5));
        tab.setBackground(touch(Color.TRANSPARENT, 18));
        tab.addView(glyph(context.getDrawable(resource), foreground), new LinearLayout.LayoutParams(dp(17), dp(17)));
        TextView title = hubText(label, 11, foreground, selected ? 650 : 500);
        title.setGravity(Gravity.CENTER);
        title.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);
        add(tab, title, 5);
        tab.setSelected(selected);
        tab.setFocusable(true);
        tab.setContentDescription(label);
        tab.setOnClickListener(v -> action.run());
        row.addView(tab, new LinearLayout.LayoutParams(0, -1, 1));
    }

    public LinearLayout roomPanel(boolean grouped) {
        LinearLayout card = column();
        int horizontal = grouped ? 12 : 9;
        card.setPadding(dp(horizontal), dp(grouped ? 8 : 2), dp(horizontal), dp(grouped ? 10 : 2));
        card.setBackground(shape(HUB_GLASS, 19));
        return card;
    }

    public void folderFilter(LinearLayout row, String label, boolean selected, Runnable action) {
        Button chip = button(label, action);
        chip.setTextSize(10);
        chip.setMinHeight(dp(30));
        chip.setMinimumHeight(dp(30));
        chip.setPadding(dp(8), dp(3), dp(8), dp(3));
        chip.setTextColor(selected ? accent : HUB_TEXT);
        chip.setBackground(touch(selected ? (accent & 0x00ffffff) | 0x21000000 : HUB_RAISED, 18));
        chip.setSelected(selected);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.setMarginEnd(dp(8));
        row.addView(chip, params);
    }

    public View roomRow(String title, String detail, int unread, Drawable icon, Drawable kind,
                        Drawable arrow, Runnable open) {
        LinearLayout row = line();
        row.setMinimumHeight(dp(50));
        row.setPadding(dp(2), dp(5), dp(2), dp(5));
        row.setBackground(touch(Color.TRANSPARENT, 12));
        FrameLayout badge = new FrameLayout(context);
        badge.setBackground(shape(blend(HUB_RAISED, accent, .09f), 12));
        badge.addView(glyph(icon, accent), new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        if (kind != null) {
            ImageView marker = glyph(kind, HUB_MUTED);
            marker.setPadding(dp(2), dp(2), dp(2), dp(2));
            marker.setBackground(shape(HUB_SURFACE, 6));
            badge.addView(marker, new FrameLayout.LayoutParams(dp(13), dp(13), Gravity.END | Gravity.BOTTOM));
        }
        LinearLayout.LayoutParams artwork = new LinearLayout.LayoutParams(dp(36), dp(36));
        artwork.setMarginEnd(dp(8));
        row.addView(badge, artwork);
        LinearLayout content = column();
        TextView heading = hubText(title, 12, HUB_TEXT, 650);
        heading.setSingleLine(true);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        content.addView(heading);
        if (!detail.isEmpty()) {
            TextView summary = hubText(detail, 11, HUB_MUTED, 450);
            summary.setSingleLine(true);
            summary.setEllipsize(TextUtils.TruncateAt.END);
            add(content, summary, 3);
        }
        row.addView(content, new LinearLayout.LayoutParams(0, -2, 1));
        if (unread > 0) {
            TextView count = hubText(Integer.toString(unread), 11, Color.WHITE, 650);
            count.setGravity(Gravity.CENTER);
            count.setMinWidth(dp(21));
            count.setPadding(dp(5), dp(3), dp(5), dp(3));
            count.setBackground(shape(blend(background, accent, .62f), 12));
            row.addView(count);
        } else if (arrow != null) {
            row.addView(glyph(arrow, HUB_MUTED), new LinearLayout.LayoutParams(dp(14), dp(14)));
        }
        row.setFocusable(true);
        row.setOnClickListener(v -> open.run());
        return row;
    }

    public View infoFact(String title, String value, Drawable icon) {
        LinearLayout row = line();
        row.setMinimumHeight(dp(36));
        row.setPadding(0, dp(4), 0, dp(4));
        LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(15), dp(15));
        iconSize.setMarginEnd(dp(8));
        row.addView(glyph(icon, accent), iconSize);
        LinearLayout.LayoutParams titleSize = new LinearLayout.LayoutParams(0, -2, .40f);
        titleSize.setMarginEnd(dp(8));
        row.addView(hubText(title, 12, HUB_MUTED, 500), titleSize);
        row.addView(hubText(value, 12, HUB_TEXT, 550), new LinearLayout.LayoutParams(0, -2, .60f));
        return row;
    }

    public View infoLink(String title, String hostname, Drawable icon, Drawable external, Consumer<View> open) {
        LinearLayout row = line();
        row.setMinimumHeight(dp(44));
        row.setPadding(0, dp(5), 0, dp(5));
        row.setBackground(touch(Color.TRANSPARENT, 12));
        LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(15), dp(15));
        iconSize.setMarginEnd(dp(8));
        row.addView(glyph(icon, accent), iconSize);
        LinearLayout labels = column();
        labels.addView(hubText(title, 12, HUB_TEXT, 600));
        if (!hostname.isEmpty()) {
            add(labels, hubText(hostname, 11, HUB_MUTED, 500), 2);
        }
        LinearLayout.LayoutParams labelSize = new LinearLayout.LayoutParams(0, -2, 1);
        labelSize.setMarginEnd(dp(8));
        row.addView(labels, labelSize);
        row.addView(glyph(external, HUB_MUTED), new LinearLayout.LayoutParams(dp(14), dp(14)));
        row.setFocusable(true);
        row.setOnClickListener(open::accept);
        return row;
    }

    public void styleRoomSearch(EditText search, Drawable icon) {
        icon.setTint(HUB_MUTED);
        icon.setBounds(0, 0, dp(18), dp(18));
        search.setCompoundDrawablesRelative(icon, null, null, null);
        search.setCompoundDrawablePadding(dp(8));
        search.setMinimumHeight(dp(42));
        search.setTextColor(HUB_TEXT);
        search.setHintTextColor(HUB_MUTED);
        search.setTextSize(12);
        search.setBackground(shape(HUB_GLASS, 22));
    }

    public TextView hubText(String value, int size, int color, int weight) {
        TextView label = new TextView(context);
        styleHubText(label, value, size, color, weight);
        return label;
    }

    private void styleHubText(TextView label, String value, int size, int color, int weight) {
        label.setText(value);
        label.setTextColor(color);
        label.setTextSize(size);
        label.setIncludeFontPadding(false);
        if (typography != null && Build.VERSION.SDK_INT >= 26) {
            label.setTypeface(typography);
            label.setFontVariationSettings("'wght' " + weight);
        } else {
            label.setTypeface(Build.VERSION.SDK_INT >= 28 ? Typeface.create(Typeface.DEFAULT, weight, false)
                    : Typeface.create(weight >= 550 ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        }
        label.setLineSpacing(0, 1);
    }

    public Drawable glass(boolean selected) {
        return touch(selected ? HUB_RAISED : HUB_GLASS, 22);
    }

    public boolean narrow() {
        int width = context.getResources().getConfiguration().screenWidthDp;
        return width > 0 && width < 360;
    }

    public View rule(int start) {
        View rule = new View(context);
        rule.setBackgroundColor(0x19e8ecf0);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        layout.setMarginStart(dp(start));
        rule.setLayoutParams(layout);
        rule.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return rule;
    }

    public TextView directoryHeading(String label, int icon) {
        TextView heading = hubText(label, 15, HUB_TEXT, 600);
        Drawable mark = context.getDrawable(icon);
        mark.setTint(HUB_MUTED);
        mark.setBounds(0, 0, dp(17), dp(17));
        heading.setCompoundDrawablesRelative(mark, null, null, null);
        heading.setCompoundDrawablePadding(dp(8));
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setMinimumHeight(dp(34));
        return heading;
    }

    public View directoryEntry(String title, String detail, String role, int roleTint, String memberCount,
                               Drawable photo, int people, int more, String label, String menuLabel,
                               Runnable open, Consumer<View> menu) {
        LinearLayout card = line();
        card.setGravity(Gravity.TOP);
        card.setPadding(dp(6), dp(6), dp(3), dp(6));
        GradientDrawable edge = shape(HUB_GLASS, 19);
        edge.setStroke(Math.max(1, dp(1) / 2), 0x19e8ecf0);
        card.setBackground(edge);

        LinearLayout row = line();
        row.setBackground(touch(Color.TRANSPARENT, 13));
        int size = narrow() ? 37 : 41;
        LinearLayout.LayoutParams artwork = new LinearLayout.LayoutParams(dp(size), dp(size));
        artwork.setMarginEnd(dp(narrow() ? 8 : 10));
        if (photo == null) {
            String monogram = title.isEmpty() ? "" : title.substring(0, title.offsetByCodePoints(0, 1));
            TextView letter = hubText(monogram, 22, accent, 650);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(shape(HUB_RAISED, 13));
            row.addView(letter, artwork);
        } else {
            ImageView mark = image(photo);
            mark.setBackground(shape(HUB_RAISED, 13));
            row.addView(mark, artwork);
        }
        LinearLayout copy = column();
        LinearLayout top = line();
        TextView name = hubText(title, narrow() ? 12 : 14, HUB_TEXT, 620);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        if (!role.isEmpty()) {
            TextView badge = roleTag(role, roleTint);
            badge.setMaxWidth(dp(narrow() ? 68 : 88));
            badge.setSingleLine(true);
            badge.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tag = new LinearLayout.LayoutParams(-2, -2);
            tag.setMarginStart(dp(4));
            tag.setMarginEnd(dp(5));
            top.addView(badge, tag);
        }
        if (!memberCount.isEmpty()) {
            top.addView(meta(people, memberCount, memberCount, 15, HUB_MUTED, null));
        }
        copy.addView(top, new LinearLayout.LayoutParams(-1, -2));
        TextView description = hubText(detail, 12, HUB_MUTED, 450);
        description.setSingleLine(true);
        description.setEllipsize(TextUtils.TruncateAt.END);
        add(copy, description, 3);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        row.setContentDescription(label);
        row.setFocusable(true);
        row.setOnClickListener(v -> open.run());
        row.setMinimumHeight(dp(size));
        card.addView(row, new LinearLayout.LayoutParams(0, -2, 1));

        ImageButton overflow = anchorButton(more, menuLabel, HUB_MUTED, menu);
        overflow.setBackground(touch(Color.TRANSPARENT, 16));
        overflow.setPadding(dp(6), dp(6), dp(6), dp(6));
        card.addView(overflow, new LinearLayout.LayoutParams(dp(32), dp(34)));
        return card;
    }

    public TextView roleTag(String role, int tint) {
        TextView badge = hubText(role, 11, tint, 550);
        badge.setPadding(dp(6), dp(3), dp(6), dp(3));
        badge.setBackground(shape((tint & 0x00ffffff) | 0x1a000000, 8));
        return badge;
    }

    public View emptyPins(String title, String detail, int pin, int plus, Consumer<View> open) {
        LinearLayout row = line();
        row.setPadding(dp(11), dp(8), dp(11), dp(8));
        row.setMinimumHeight(dp(52));
        GradientDrawable edge = shape(0x101e282c, 13);
        edge.setStroke(Math.max(1, dp(1)), 0x31e8ecf0, dp(3), dp(3));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(PRESSED), edge, shape(Color.WHITE, 13)));
        row.addView(glyph(context.getDrawable(pin), HUB_MUTED), new LinearLayout.LayoutParams(dp(18), dp(18)));
        LinearLayout copy = column();
        copy.addView(hubText(title, 13, HUB_MUTED, 500));
        add(copy, hubText(detail, 11, HUB_MUTED, 450), 4);
        LinearLayout.LayoutParams text = new LinearLayout.LayoutParams(0, -2, 1);
        text.setMarginStart(dp(9));
        row.addView(copy, text);
        row.addView(glyph(context.getDrawable(plus), HUB_MUTED), new LinearLayout.LayoutParams(dp(18), dp(18)));
        row.setFocusable(true);
        row.setContentDescription(title);
        row.setOnClickListener(open::accept);
        return row;
    }

    private ImageView glyph(Drawable image, int color) {
        ImageView glyph = new GiftArtworkView(context);
        glyph.setImageDrawable(image);
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (color != 0) {
            glyph.setImageTintList(ColorStateList.valueOf(color));
        }
        return glyph;
    }

    private static int blend(int base, int accent, float amount) {
        return Color.rgb(
                Math.round(Color.red(base) + (Color.red(accent) - Color.red(base)) * amount),
                Math.round(Color.green(base) + (Color.green(accent) - Color.green(base)) * amount),
                Math.round(Color.blue(base) + (Color.blue(accent) - Color.blue(base)) * amount));
    }

    public LinearLayout card() {
        LinearLayout card = column();
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(shape(SURFACE, 16));
        return card;
    }

    public void gradient(LinearLayout layout, int start, int end) {
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {start, end});
        drawable.setCornerRadius(dp(16));
        layout.setBackground(drawable);
    }

    public void add(LinearLayout target, View view, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        target.addView(view, params);
    }

    public Button button(String title, Runnable action) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextColor(accent);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setMinimumHeight(dp(44));
        button.setPadding(dp(10), 0, dp(10), 0);
        button.setBackground(touch(Color.TRANSPARENT, 14));
        button.setOnClickListener(view -> action.run());
        return button;
    }

    public void primary(LinearLayout target, String title, Runnable action) {
        Button button = button(title, action);
        button.setTextColor(background);
        button.setBackground(touch(accent, 14));
        add(target, button, 12);
    }

    public TextView title(String label) {
        return text(label, 21, TEXT, true);
    }

    public TextView section(String label) {
        return text(label, 16, TEXT, true);
    }

    public TextView caption(String label) {
        return text(label, 14, MUTED, false);
    }

    public TextView text(String label, int size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextColor(color);
        text.setTextSize(size);
        text.setIncludeFontPadding(false);
        text.setLineSpacing(dp(2), 1);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return text;
    }

    public LinearLayout entry(String title, String detail, String end, Drawable icon, Runnable open) {
        LinearLayout row = line();
        row.setPadding(dp(10), dp(9), dp(8), dp(9));
        row.setMinimumHeight(dp(54));
        row.setBackground(touch(Color.TRANSPARENT, 12));
        if (icon != null) {
            ImageView mark = image(icon);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(45), dp(45));
            params.setMarginEnd(dp(10));
            row.addView(mark, params);
        }
        LinearLayout copy = column();
        copy.addView(section(title));
        if (!detail.isEmpty()) {
            TextView summary = caption(detail);
            summary.setMaxLines(2);
            summary.setEllipsize(TextUtils.TruncateAt.END);
            add(copy, summary, 4);
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        if (!end.isEmpty()) {
            TextView tag = text(end, 13, accent, true);
            tag.setPadding(dp(8), 0, 0, 0);
            row.addView(tag, new LinearLayout.LayoutParams(-2, -2));
        }
        if (open != null) {
            row.setFocusable(true);
            row.setOnClickListener(view -> open.run());
        }
        return row;
    }

    public ImageView image(Drawable drawable) {
        ImageView image = new ImageView(context);
        image.setImageDrawable(drawable);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(shape(SURFACE, 12));
        image.setClipToOutline(true);
        return image;
    }

    public void cover(LinearLayout parent, Drawable drawable, String description, Runnable action) {
        ImageView image = image(drawable);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (!description.isEmpty()) {
            image.setContentDescription(description);
        }
        if (action != null) {
            image.setFocusable(true);
            image.setOnClickListener(view -> action.run());
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(184));
        params.topMargin = dp(8);
        parent.addView(image, params);
    }

    public EditText search(String hint, String value, Consumer<String> onText) {
        EditText search = new EditText(context);
        search.setSingleLine(true);
        search.setText(value);
        search.setTextColor(TEXT);
        search.setHintTextColor(MUTED);
        search.setHint(hint);
        search.setTextSize(15);
        if (Build.VERSION.SDK_INT >= 26) {
            search.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | (Build.VERSION.SDK_INT >= 26 ? EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING : 0));
        search.setPadding(dp(12), 0, dp(12), 0);
        search.setMinimumHeight(dp(48));
        search.setBackground(shape(SURFACE, 14));
        search.clearFocus();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                onText.accept(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        return search;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private Drawable touch(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(PRESSED), shape(color, radius),
                shape(Color.WHITE, radius));
    }

    public int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
