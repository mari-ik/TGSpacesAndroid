package dev.enodia.spaces.ui.gifts;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import dev.enodia.spaces.ui.R;
import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

/** Account-independent gallery and viewer for profile and space inventories. */
public final class GiftScreens {
    public enum Placement { SHOWCASE, AVATAR, NAME }

    public static final class Item {
        public final String id;
        public final String title;
        public final String author;
        public final String artwork;
        final int tint;

        public Item(String id, String title, String author, String artwork, int tint) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.artwork = artwork;
            this.tint = tint;
        }
    }

    public static final class Placements {
        public final IdentityPresentation owner;
        public final boolean showcase;
        public final boolean avatar;
        public final boolean name;

        public Placements(IdentityPresentation owner, boolean showcase, boolean avatar, boolean name) {
            this.owner = owner;
            this.showcase = showcase;
            this.avatar = avatar;
            this.name = name;
        }
    }

    private final Context context;
    private final IdentityMark.Artwork artwork;
    private final Typeface listingTypeface;
    private final ShowcaseTheme theme = ShowcaseTheme.dark();
    private static final int BACKGROUND = 0xff111315;
    private static final int ACCENT = 0xff99d6e8;
    private static final int SHEET = 0xff181e20;
    private static final int SHEET_LINE = 0xff303b3f;
    private static final int CHECKED_TILE = 0xff25363c;
    private static final Object SCROLL_TAG = new Object();

    public GiftScreens(Context context, IdentityMark.Artwork artwork, Typeface listingTypeface) {
        this.context = context;
        this.artwork = artwork;
        this.listingTypeface = Build.VERSION.SDK_INT >= 28
                ? Typeface.create(listingTypeface, 500, false) : listingTypeface;
    }

    public TextView listingTitle(String title, int tint) {
        int muted = theme.secondaryTextColor;
        int color = Color.rgb(
                Math.round(Color.red(muted) * .65f + Color.red(tint) * .35f),
                Math.round(Color.green(muted) * .65f + Color.green(tint) * .35f),
                Math.round(Color.blue(muted) * .65f + Color.blue(tint) * .35f));
        TextView label = text(title, 14, color, false);
        label.setTypeface(listingTypeface);
        label.setGravity(Gravity.CENTER);
        label.setIncludeFontPadding(false);
        label.setLineSpacing(0, 1.4f);
        label.setMaxLines(2);
        label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(dp(4), 0, dp(4), 0);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return label;
    }

    public void retainScroll(View screen, int offset, IntConsumer changed) {
        ScrollView scroll = screen.findViewWithTag(SCROLL_TAG);
        if (scroll == null) {
            return;
        }
        scroll.post(() -> {
            scroll.scrollTo(0, offset);
            scroll.setOnScrollChangeListener((view, x, y, previousX, previousY) -> changed.accept(y));
        });
    }

    public View notice(String title, String message, Runnable back) {
        LinearLayout screen = screen(title, back);
        LinearLayout body = addScrollBody(screen);
        TextView text = text(message, 15, theme.secondaryTextColor, false);
        text.setGravity(Gravity.CENTER);
        text.setPadding(dp(12), dp(28), dp(12), dp(28));
        body.addView(text, margin(4, 0));
        return screen;
    }

    public View gallery(String title, String caption, List<Item> items, Runnable back,
                        Consumer<String> open, Runnable primaryAction, String primaryLabel) {
        LinearLayout screen = screen(title, back);
        LinearLayout body = addScrollBody(screen);
        body.addView(text(caption, 16, theme.textColor, true), margin(4, 12));
        if (primaryAction != null) {
            body.addView(action(primaryLabel, primaryAction), margin(0, 10));
        }
        if (items.isEmpty()) {
            TextView empty = text(context.getString(R.string.gifts_ui_empty_gallery), 15, theme.secondaryTextColor, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(28), dp(12), dp(28));
            body.addView(empty, margin(4, 0));
            return screen;
        }

        GridLayout grid = new GridLayout(context);
        int columns = context.getResources().getConfiguration().screenWidthDp >= 560 ? 4 : 3;
        grid.setColumnCount(columns);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        for (int index = 0; index < items.size(); index++) {
            Item gift = items.get(index);
            LinearLayout card = column();
            card.setGravity(Gravity.CENTER);
            card.setBackground(ripple(theme.surfaceColor, 14));
            card.setPadding(dp(7), dp(9), dp(7), dp(9));
            ImageView image = image(gift.artwork);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(image, new LinearLayout.LayoutParams(-1, dp(94)));
            TextView name = listingTitle(gift.title, gift.tint);
            card.addView(name, margin(4, 0));
            card.setContentDescription(gift.title);
            card.setOnClickListener(view -> open.accept(gift.id));
            GridLayout.LayoutParams slot = new GridLayout.LayoutParams(
                    GridLayout.spec(index / columns, GridLayout.FILL),
                    GridLayout.spec(index % columns, GridLayout.FILL, 1f));
            slot.width = 0;
            slot.height = dp(143);
            slot.setMargins(dp(3), dp(3), dp(3), dp(3));
            grid.addView(card, slot);
        }
        body.addView(grid, margin(0, 0));
        return screen;
    }

    /** Index is zero-based. Null edge actions disable the corresponding carousel button. */
    public View detail(Item gift, int index, int count, Placements placements, Runnable back,
                       Runnable previous, Runnable next, Runnable author,
                       BiConsumer<Placement, Boolean> toggle) {
        FrameLayout overlay = new FrameLayout(context);
        overlay.setBackgroundColor(0x98070c0e);
        overlay.setOnClickListener(view -> back.run());
        overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        android.content.res.Configuration viewport = context.getResources().getConfiguration();
        int width = Math.max(240, Math.min(368, Math.round(viewport.screenWidthDp * .74f)));
        width = Math.min(width, Math.max(1, viewport.screenWidthDp - 24));
        int height = dp(Math.max(100, viewport.screenHeightDp - 36));
        ScrollView scroll = new ScrollView(context) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int available = Math.min(height, MeasureSpec.getSize(heightSpec));
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setTag(SCROLL_TAG);
        scroll.setBackground(outlined(SHEET, SHEET_LINE, 22));
        scroll.setClipToOutline(true);
        scroll.setClickable(true);
        overlay.addView(scroll, new FrameLayout.LayoutParams(dp(width), -2, Gravity.CENTER));

        LinearLayout body = column();
        body.setPadding(dp(14), dp(6), dp(14), dp(7));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        LinearLayout header = row();
        TextView heading = text(context.getString(R.string.gifts_ui_title), 13, theme.textColor, true);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        Button dismiss = arrow("×", R.string.gifts_ui_close, back);
        dismiss.setTextSize(21);
        dismiss.setTextColor(theme.textColor);
        dismiss.setMinimumWidth(0);
        dismiss.setMinWidth(0);
        dismiss.setMinHeight(0);
        dismiss.setPadding(0, 0, 0, 0);
        dismiss.setBackground(ripple(0xff242d30, 22));
        header.addView(dismiss, square(36));
        body.addView(header, margin(0, 0));

        ImageView art = image(gift.artwork);
        art.setContentDescription(gift.title);
        int artHeight = Math.max(108, Math.min(Math.round(width * .61f), viewport.screenHeightDp / 3));
        body.addView(art, new LinearLayout.LayoutParams(-1, dp(artHeight)));
        carouselGesture(art, previous, next);
        TextView title = text(gift.title, 21, theme.textColor, true);
        title.setGravity(Gravity.CENTER);
        body.addView(title, margin(3, 0));
        String credit = context.getString(R.string.gifts_ui_author, gift.author);
        TextView byline = text(credit + (author == null ? "" : "  ›"), 11, ACCENT, false);
        byline.setGravity(Gravity.CENTER);
        byline.setPadding(dp(7), dp(6), dp(7), dp(6));
        if (author != null) {
            byline.setBackground(ripple(Color.TRANSPARENT, 12));
            byline.setOnClickListener(view -> author.run());
        }
        body.addView(byline, margin(0, 0));

        if (placements != null && toggle != null) {
            LinearLayout options = row();
            options.setBaselineAligned(false);
            ImageView shelf = new ImageView(context);
            shelf.setImageResource(R.drawable.gifts_ui_shelf_symbol);
            shelf.setColorFilter(theme.secondaryTextColor);
            shelf.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            IdentityPresentation owner = placements.owner;
            View avatar = IdentityMark.avatar(context, owner.withGifts("", gift.artwork), artwork, 34);
            String firstName = owner.name.split("\\s+", 2)[0];
            View name = IdentityMark.name(context, owner.withName(firstName).withGifts(gift.artwork, ""), artwork,
                    12, theme.textColor, true);
            appendOption(options, shelf, R.string.gifts_ui_showcase, Placement.SHOWCASE, placements.showcase, toggle);
            appendOption(options, avatar, R.string.gifts_ui_avatar, Placement.AVATAR, placements.avatar, toggle);
            appendOption(options, name, R.string.gifts_ui_name, Placement.NAME, placements.name, toggle);
            body.addView(options, margin(7, 0));
        }

        if (count > 1) {
            LinearLayout navigation = row();
            navigation.setGravity(Gravity.CENTER);
            boolean rtl = viewport.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            navigation.addView(arrow(rtl ? "›" : "‹", R.string.gifts_ui_previous, previous), square(44));
            TextView position = text(context.getString(R.string.gifts_ui_position, index + 1, count),
                    12, theme.secondaryTextColor, false);
            position.setGravity(Gravity.CENTER);
            position.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            navigation.addView(position, new LinearLayout.LayoutParams(dp(48), dp(38)));
            navigation.addView(arrow(rtl ? "‹" : "›", R.string.gifts_ui_next, next), square(44));
            body.addView(navigation, margin(0, 0));
        }
        return overlay;
    }

    private void appendOption(LinearLayout parent, View sample, int label, Placement placement,
                              boolean checked, BiConsumer<Placement, Boolean> toggle) {
        FrameLayout tile = new FrameLayout(context);
        tile.setBackground(outlined(checked ? CHECKED_TILE : SHEET, checked ? ACCENT : SHEET_LINE, 13));
        tile.setClipChildren(false);
        sample.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        FrameLayout.LayoutParams samplePosition = new FrameLayout.LayoutParams(
                placement == Placement.NAME ? -1 : dp(34), dp(34), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        samplePosition.topMargin = dp(12);
        if (placement == Placement.NAME) {
            samplePosition.setMarginStart(dp(8));
            samplePosition.setMarginEnd(dp(8));
        }
        tile.addView(sample, samplePosition);

        TextView mark = text(checked ? "✓" : "", 10, SHEET, true);
        mark.setGravity(Gravity.CENTER);
        mark.setIncludeFontPadding(false);
        mark.setBackground(outlined(checked ? ACCENT : SHEET, checked ? ACCENT : theme.secondaryTextColor, 11));
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams markPosition = new FrameLayout.LayoutParams(dp(13), dp(13), Gravity.TOP | Gravity.END);
        markPosition.topMargin = dp(5);
        markPosition.setMarginEnd(dp(5));
        tile.addView(mark, markPosition);

        CheckBox control = new CheckBox(context);
        control.setText(label);
        control.setTextColor(theme.textColor);
        control.setTextSize(10);
        control.setIncludeFontPadding(false);
        control.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        control.setPadding(dp(3), 0, dp(3), dp(7));
        control.setButtonDrawable((android.graphics.drawable.Drawable) null);
        control.setBackground(ripple(Color.TRANSPARENT, 13));
        control.setChecked(checked);
        control.setOnCheckedChangeListener((button, value) -> toggle.accept(placement, value));
        tile.addView(control, new FrameLayout.LayoutParams(-1, -1));
        int tileHeight = Math.round(74 + 17 * Math.max(0f, context.getResources().getConfiguration().fontScale - 1f));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, dp(tileHeight), 1f);
        if (parent.getChildCount() > 0) {
            position.setMarginStart(dp(6));
        }
        parent.addView(tile, position);
    }

    private GradientDrawable outlined(int tint, int outline, int radius) {
        GradientDrawable result = panel(tint, radius);
        result.setStroke(dp(1), outline);
        return result;
    }

    private void carouselGesture(View art, Runnable previous, Runnable next) {
        if (previous == null && next == null) {
            return;
        }
        GestureDetector detector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent start) {
                return true;
            }

            @Override public boolean onFling(MotionEvent start, MotionEvent end, float velocityX, float velocityY) {
                if (start == null) {
                    return false;
                }
                float horizontal = end.getX() - start.getX();
                if (Math.abs(horizontal) < dp(36) || Math.abs(horizontal) <= Math.abs(end.getY() - start.getY())) {
                    return false;
                }
                boolean rtl = context.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
                Runnable step = (horizontal < 0) != rtl ? next : previous;
                if (step == null) {
                    return false;
                }
                step.run();
                return true;
            }
        });
        art.setOnTouchListener((view, event) -> detector.onTouchEvent(event));
    }

    private LinearLayout screen(String title, Runnable back) {
        LinearLayout screen = column();
        screen.setBackgroundColor(BACKGROUND);
        LinearLayout header = row();
        boolean rtl = context.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        header.addView(arrow(rtl ? "›" : "‹", R.string.gifts_ui_back, back), square(48));
        TextView heading = text(title, 19, theme.textColor, true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            heading.setAccessibilityHeading(true);
        }
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        screen.addView(header, margin(0, 0));
        return screen;
    }

    private LinearLayout addScrollBody(LinearLayout screen) {
        ScrollView scroll = new ScrollView(context);
        scroll.setTag(SCROLL_TAG);
        scroll.setClipToPadding(false);
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout body = column();
        body.setPadding(dp(13), dp(8), dp(13), dp(16));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        return body;
    }

    private Button arrow(String shape, int label, Runnable action) {
        Button view = button(shape);
        view.setTextSize(27);
        view.setContentDescription(context.getString(label));
        view.setEnabled(action != null);
        view.setAlpha(action == null ? .35f : 1f);
        if (action != null) {
            view.setOnClickListener(target -> action.run());
        }
        return view;
    }

    private Button action(String label, Runnable action) {
        Button view = button(label);
        view.setOnClickListener(target -> action.run());
        return view;
    }

    private Button button(String label) {
        Button view = new Button(context);
        view.setText(label);
        view.setTextColor(ACCENT);
        view.setTextSize(14);
        view.setAllCaps(false);
        view.setMinHeight(dp(44));
        view.setPadding(dp(8), 0, dp(8), 0);
        view.setBackground(ripple(Color.TRANSPARENT, 12));
        return view;
    }

    private ImageView image(String key) {
        ImageView view = new GiftArtworkView(context);
        view.setImageDrawable(artwork.drawable(key));
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return view;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LinearLayout.LayoutParams square(int size) {
        return new LinearLayout.LayoutParams(dp(size), dp(size));
    }

    private LinearLayout.LayoutParams margin(int top, int bottom) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.topMargin = dp(top);
        layout.bottomMargin = dp(bottom);
        return layout;
    }

    private RippleDrawable ripple(int tint, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(theme.rippleColor), panel(tint, radius),
                panel(Color.WHITE, radius));
    }

    private GradientDrawable panel(int tint, int radius) {
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(tint);
        panel.setCornerRadius(dp(radius));
        return panel;
    }

    private int dp(int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }
}
