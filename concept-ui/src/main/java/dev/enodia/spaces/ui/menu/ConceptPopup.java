package dev.enodia.spaces.ui.menu;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.Consumer;
import java.util.List;
import java.util.function.IntConsumer;

import dev.enodia.spaces.ui.style.ConceptTypography;
import dev.enodia.spaces.ui.style.GlassBackdrop;
import java.util.function.IntFunction;

/** The anchored menu treatment shared by the concept directories and detail screens. */
public final class ConceptPopup {
    private static final int TEXT = 0xffe8ecee;
    private static final int MUTED = 0xffa4acb1;
    private static final int ACCENT = 0xff99d6e8;
    private static final int MATCH = -1;
    private static final int WRAP = -2;

    public static final class Action {
        public final String label;
        public final String detail;
        public final int icon;
        public final boolean groupStart;
        public final Runnable click;

        public Action(String label, int icon, Runnable click) {
            this(label, null, icon, false, click);
        }

        public Action(String label, String detail, int icon, boolean groupStart, Runnable click) {
            this.label = label;
            this.detail = detail;
            this.icon = icon;
            this.groupStart = groupStart;
            this.click = click;
        }
    }

    private final Context context;
    private final Typeface family;
    private final Dialog dialog;
    private final FrameLayout layer;
    private final ScrollView panel;
    private final LinearLayout content;
    private final View surface;

    private ConceptPopup(Context context, String title) {
        this(context, title, null);
    }

    private ConceptPopup(Context context, String title, View backdropSource) {
        this.context = context;
        View backdrop = GlassBackdrop.create(context, backdropSource, 12f, false);
        family = ConceptTypography.family(context);
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        layer = new FrameLayout(context);
        layer.setOnClickListener(view -> dialog.dismiss());
        layer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel = new ScrollView(context);
        panel.setFillViewport(false);
        panel.setVerticalScrollBarEnabled(false);
        panel.setClickable(true);
        panel.setClipToOutline(true);
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                backdrop == null ? new int[]{0xf624282b, 0xf6191c1f, 0xf3191c1f}
                        : new int[]{0xaa24282b, 0xa5191c1f, 0xaa191c1f});
        glass.setCornerRadius(dp(14));
        glass.setStroke(dp(1), 0x20e0ebf0);
        panel.setBackground(glass);
        if (Build.VERSION.SDK_INT >= 28) {
            panel.setAccessibilityPaneTitle(title);
        }
        content = column();
        content.setPadding(dp(4), dp(4), dp(4), dp(4));
        panel.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        if (backdrop == null) {
            surface = panel;
        } else {
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(Color.TRANSPARENT);
            outline.setCornerRadius(dp(14));
            FrameLayout glassSurface = new FrameLayout(context);
            glassSurface.setBackground(outline);
            glassSurface.setClipToOutline(true);
            glassSurface.addView(backdrop, new FrameLayout.LayoutParams(MATCH, MATCH));
            glassSurface.addView(panel, new FrameLayout.LayoutParams(MATCH, MATCH));
            surface = glassSurface;
        }
        surface.setElevation(dp(10));
        layer.addView(surface, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));
        dialog.setContentView(layer);
        dialog.setCancelable(true);
    }

    public static void choose(Context context, View anchor, String title, String[] labels,
                              int[] icons, String[] details, int selected, IntConsumer choose) {
        ConceptPopup popup = new ConceptPopup(context, title);
        popup.addOptions(labels, details, index -> popup.iconAt(icons, index),
                selection(labels.length, selected), choose);
        popup.show(anchor);
    }

    public static void commands(Context context, View anchor, String title, String[] labels,
                                int[] icons, String[] trailing, IntConsumer execute) {
        commands(context, anchor, title, labels, icons, trailing, -1, execute);
    }

    public static void commands(Context context, View anchor, String title, String[] labels,
                                int[] icons, String[] trailing, int selected, IntConsumer execute) {
        commands(context, anchor, null, title, labels, icons, trailing, selected, execute);
    }

    public static void commands(Context context, View anchor, View backdrop, String title, String[] labels,
                                int[] icons, String[] trailing, int selected, IntConsumer execute) {
        ConceptPopup popup = new ConceptPopup(context, title, backdrop);
        for (int index = 0; index < labels.length; index++) {
            int choice = index;
            LinearLayout row = popup.rowWithArtwork(popup.iconAt(icons, index));
            row.addView(popup.text(labels[index], 13, TEXT, 500),
                    new LinearLayout.LayoutParams(0, WRAP, 1));
            if (choice == selected) {
                row.addView(popup.icon(dev.enodia.spaces.ui.R.drawable.concept_popup_check, ACCENT),
                        new LinearLayout.LayoutParams(popup.dp(16), popup.dp(16)));
                row.setSelected(true);
            } else if (trailing[index] != null) {
                row.addView(popup.text(trailing[index], 11, MUTED, 400));
            }
            row.setFocusable(true);
            row.setOnClickListener(view -> {
                popup.dialog.dismiss();
                execute.accept(choice);
            });
            popup.content.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
        }
        popup.show(anchor);
    }

    public static void actionMenu(Context context, View anchor, String title, List<Action> actions) {
        ConceptPopup popup = new ConceptPopup(context, title);
        popup.addActions(actions);
        popup.show(anchor);
    }

    private void addActions(List<Action> actions) {
        for (Action action : actions) {
            if (action.groupStart && content.getChildCount() > 0) {
                addSeparator();
            }
            View.OnClickListener click = action.click == null ? null : view -> {
                dialog.dismiss();
                action.click.run();
            };
            addRow(action.label, action.detail, menuIcon(action.icon), false, false, false, click);
        }
    }

    public static void chooseWithArtwork(Context context, View anchor, String title, String[] labels,
                                         String[] details, IntFunction<View> artwork,
                                         int selected, IntConsumer choose) {
        chooseWithArtwork(context, anchor, title, labels, details, artwork, selected, -1, choose);
    }

    public static void chooseWithArtwork(Context context, View anchor, String title, String[] labels,
                                         String[] details, IntFunction<View> artwork, int selected,
                                         int dividerAfter, IntConsumer choose) {
        ConceptPopup popup = new ConceptPopup(context, title);
        for (int index = 0; index < labels.length; index++) {
            int choice = index;
            popup.addRow(labels[index], details == null ? null : details[index], artwork.apply(index),
                    index == selected, true, view -> {
                        popup.dialog.dismiss();
                        choose.accept(choice);
                    });
            if (index == dividerAfter && index + 1 < labels.length) {
                popup.addSeparator();
            }
        }
        popup.show(anchor);
    }

    public static void options(Context context, View anchor, String title, String[] labels,
                               int[] icons, String[] details, boolean[] selected, IntConsumer choose) {
        ConceptPopup popup = new ConceptPopup(context, title);
        popup.addOptions(labels, details, index -> popup.iconAt(icons, index), selected, choose);
        popup.show(anchor);
    }

    public static void toggles(Context context, View anchor, String title, String[] labels,
                               String[] descriptions, int[] icons, boolean[] checked, IntConsumer toggle) {
        toggles(context, anchor, title, labels, descriptions, icons, checked,
                java.util.Collections.emptyList(), toggle);
    }

    public static void toggles(Context context, View anchor, String title, String[] labels,
                               String[] descriptions, int[] icons, boolean[] checked, List<Action> commands,
                               IntConsumer toggle) {
        ConceptPopup popup = new ConceptPopup(context, title);
        for (int index = 0; index < labels.length; index++) {
            int choice = index;
            View mark = commands.isEmpty() || icons == null || index >= icons.length
                    ? popup.iconAt(icons, index) : popup.menuIcon(icons[index]);
            popup.addToggle(labels[index], descriptions[index], mark, checked[index], () -> {
                popup.dialog.dismiss();
                toggle.accept(choice);
            });
        }
        popup.addActions(commands);
        popup.show(anchor);
    }

    public static void checklist(Context context, View anchor, String title, String[] labels,
                                 int[] icons, boolean[] selected, String clear, String apply,
                                 Consumer<boolean[]> commit) {
        ConceptPopup popup = new ConceptPopup(context, title);
        boolean[] draft = selected.clone();
        TextView heading = popup.text(title, 12, MUTED, 500);
        heading.setPadding(popup.dp(12), popup.dp(8), popup.dp(12), popup.dp(4));
        popup.content.addView(heading);
        for (int index = 0; index < labels.length; index++) {
            int choice = index;
            popup.addRow(labels[index], null, popup.iconAt(icons, index), draft[index],
                    view -> {
                        draft[choice] = !draft[choice];
                        view.setSelected(draft[choice]);
                    });
        }
        LinearLayout actions = popup.line();
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (clear != null) {
            actions.addView(popup.action(clear, () -> {
                popup.dialog.dismiss();
                commit.accept(new boolean[labels.length]);
            }));
        }
        actions.addView(popup.action(apply, () -> {
            popup.dialog.dismiss();
            commit.accept(draft);
        }));
        popup.content.addView(actions, new LinearLayout.LayoutParams(MATCH, WRAP));
        popup.show(anchor);
    }

    public static Dialog information(Context context, View anchor, String title, String body,
                                     int icon, int badgeStart, int badgeEnd, String closeLabel) {
        ConceptPopup popup = new ConceptPopup(context, title);
        popup.content.setPadding(popup.dp(10), popup.dp(8), popup.dp(10), popup.dp(12));
        LinearLayout header = popup.line();
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {badgeStart, badgeEnd});
        background.setCornerRadius(popup.dp(9));
        FrameLayout badge = new FrameLayout(context);
        badge.setBackground(background);
        badge.addView(popup.icon(icon, Color.WHITE), new FrameLayout.LayoutParams(popup.dp(18),
                popup.dp(18), Gravity.CENTER));
        header.addView(badge, new LinearLayout.LayoutParams(popup.dp(28), popup.dp(28)));
        TextView heading = popup.text(title, 14, TEXT, 650);
        heading.setPadding(popup.dp(7), 0, popup.dp(2), 0);
        header.addView(heading, new LinearLayout.LayoutParams(0, WRAP, 1));
        FrameLayout close = new FrameLayout(context);
        close.addView(popup.icon(dev.enodia.spaces.ui.R.drawable.concept_popup_close, TEXT),
                new FrameLayout.LayoutParams(popup.dp(16), popup.dp(16), Gravity.CENTER));
        close.setBackground(popup.touch(14));
        close.setContentDescription(closeLabel);
        close.setFocusable(true);
        close.setOnClickListener(view -> popup.dialog.dismiss());
        header.addView(close, new LinearLayout.LayoutParams(popup.dp(34), popup.dp(44)));
        popup.content.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));
        TextView copy = popup.text(body, 13, MUTED, 400);
        copy.setLineSpacing(popup.dp(3), 1);
        LinearLayout.LayoutParams copyPosition = new LinearLayout.LayoutParams(MATCH, WRAP);
        copyPosition.topMargin = popup.dp(5);
        popup.content.addView(copy, copyPosition);
        popup.show(anchor);
        return popup.dialog;
    }

    private static boolean[] selection(int length, int selected) {
        boolean[] marks = new boolean[length];
        if (selected >= 0 && selected < length) {
            marks[selected] = true;
        }
        return marks;
    }

    private void addOptions(String[] labels, String[] details, IntFunction<View> artwork,
                            boolean[] selected, IntConsumer choose) {
        for (int index = 0; index < labels.length; index++) {
            int choice = index;
            addRow(labels[index], details == null ? null : details[index], artwork.apply(index),
                    selected[index], view -> {
                        dialog.dismiss();
                        choose.accept(choice);
                    });
        }
    }

    private void addSeparator() {
        View line = new View(context);
        line.setBackgroundColor(0x15dfe8ed);
        LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(MATCH, dp(1));
        placement.setMargins(dp(7), dp(3), dp(7), dp(3));
        content.addView(line, placement);
    }

    private void addRow(String label, String detail, View artwork, boolean selected,
                        View.OnClickListener click) {
        addRow(label, detail, artwork, selected, false, click);
    }

    private void addRow(String label, String detail, View artwork, boolean selected,
                        boolean identity, View.OnClickListener click) {
        addRow(label, detail, artwork, selected, identity, true, click);
    }

    private void addRow(String label, String detail, View artwork, boolean selected,
                        boolean identity, boolean selectable, View.OnClickListener click) {
        LinearLayout row = rowWithArtwork(artwork, identity ? 31 : 22);
        LinearLayout copy = column();
        TextView name = text(label, 13, TEXT, 500);
        copy.addView(name, new LinearLayout.LayoutParams(MATCH, WRAP));
        if (detail != null && !detail.isEmpty()) {
            TextView secondary = text(detail, 11, MUTED, 400);
            LinearLayout.LayoutParams detailPosition = new LinearLayout.LayoutParams(MATCH, WRAP);
            detailPosition.topMargin = dp(2);
            copy.addView(secondary, detailPosition);
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, WRAP, 1));
        ImageView check = icon(dev.enodia.spaces.ui.R.drawable.concept_popup_check, ACCENT);
        LinearLayout.LayoutParams checkPosition = new LinearLayout.LayoutParams(dp(16), dp(16));
        checkPosition.setMarginStart(dp(8));
        if (selectable) {
            row.addView(check, checkPosition);
        }
        row.setSelected(selected);
        markSelection(row, name, check);
        if (click == null) {
            row.setEnabled(false);
            row.setAlpha(.48f);
            row.setBackground(null);
        } else {
            row.setFocusable(true);
            row.setOnClickListener(view -> {
                click.onClick(view);
                markSelection(row, name, check);
            });
        }
        content.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    private LinearLayout rowWithArtwork(View artwork) {
        return rowWithArtwork(artwork, 22);
    }

    private LinearLayout rowWithArtwork(View artwork, int size) {
        LinearLayout row = line();
        row.setMinimumHeight(dp(37));
        row.setPadding(dp(8), dp(4), dp(7), dp(4));
        row.setBackground(touch(10));
        if (artwork != null) {
            artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams iconPosition = new LinearLayout.LayoutParams(dp(size), dp(size));
            iconPosition.setMarginEnd(dp(7));
            row.addView(artwork, iconPosition);
        }
        return row;
    }

    private void addToggle(String label, String description, View artwork, boolean checked, Runnable toggle) {
        LinearLayout row = rowWithArtwork(artwork);
        TextView name = text(label, 13, TEXT, 500);
        name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(name, new LinearLayout.LayoutParams(0, WRAP, 1));
        FrameLayout track = new FrameLayout(context);
        track.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        track.setPadding(dp(3), 0, dp(3), 0);
        GradientDrawable trackColor = new GradientDrawable();
        trackColor.setColor(checked ? 0xff377d91 : 0xff25292d);
        trackColor.setCornerRadius(dp(10));
        trackColor.setStroke(dp(1), 0x20e0ebf0);
        track.setBackground(trackColor);
        View thumb = new View(context);
        GradientDrawable thumbColor = new GradientDrawable();
        thumbColor.setColor(Color.WHITE);
        thumbColor.setShape(GradientDrawable.OVAL);
        thumb.setBackground(thumbColor);
        thumb.setElevation(dp(1));
        track.addView(thumb, new FrameLayout.LayoutParams(dp(14), dp(14),
                Gravity.CENTER_VERTICAL | (checked ? Gravity.END : Gravity.START)));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(dp(32), dp(20));
        position.setMarginStart(dp(9));
        row.addView(track, position);
        row.setContentDescription(description);
        row.setFocusable(true);
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(checked);
            }
        });
        row.setOnClickListener(view -> toggle.run());
        content.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
    }

    private void markSelection(View row, TextView name, View check) {
        name.setTextColor(row.isSelected() ? ACCENT : TEXT);
        check.setVisibility(row.isSelected() ? View.VISIBLE : View.INVISIBLE);
    }

    private void show(View anchor) {
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        dialog.show();
        window.setLayout(MATCH, MATCH);
        surface.setVisibility(View.INVISIBLE);
        layer.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View view, int left, int top, int right, int bottom,
                                                 int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (right > left && bottom > top) {
                    layer.removeOnLayoutChangeListener(this);
                    place(anchor);
                }
            }
        });
    }

    private void place(View anchor) {
        int gap = dp(8);
        int width = Math.min(dp(216), layer.getWidth() - 2 * gap);
        int maxHeight = layer.getHeight() - 2 * gap;
        int x = (layer.getWidth() - width) / 2;
        int y;
        panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST));
        int height = panel.getMeasuredHeight();
        if (anchor != null && anchor.isShown()) {
            int[] origin = new int[2];
            int[] trigger = new int[2];
            layer.getLocationOnScreen(origin);
            anchor.getLocationOnScreen(trigger);
            int top = trigger[1] - origin[1];
            int below = top + anchor.getHeight() + dp(6);
            y = below + height <= layer.getHeight() - gap ? below : top - height - dp(6);
            x = trigger[0] - origin[0] + anchor.getWidth() - width;
        } else {
            y = (layer.getHeight() - height) / 2;
        }
        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(width, height, Gravity.TOP | Gravity.LEFT);
        position.leftMargin = Math.max(gap, Math.min(x, layer.getWidth() - gap - width));
        position.topMargin = Math.max(gap, Math.min(y, layer.getHeight() - gap - height));
        surface.setLayoutParams(position);
        surface.setVisibility(View.VISIBLE);
    }

    private TextView action(String label, Runnable click) {
        TextView action = text(label, 14, ACCENT, 600);
        action.setPadding(dp(12), 0, dp(12), 0);
        action.setMinHeight(dp(44));
        action.setGravity(Gravity.CENTER);
        action.setBackground(touch(12));
        action.setFocusable(true);
        action.setOnClickListener(view -> click.run());
        return action;
    }

    private ImageView menuIcon(int resource) {
        if (resource == 0) {
            return null;
        }
        ImageView leading = icon(resource, TEXT);
        leading.setPadding(dp(3), dp(3), dp(3), dp(3));
        return leading;
    }

    private ImageView iconAt(int[] icons, int index) {
        if (icons == null || index >= icons.length || icons[index] == 0) {
            return null;
        }
        ImageView leading = icon(icons[index], ACCENT);
        leading.setPadding(dp(3), dp(3), dp(3), dp(3));
        return leading;
    }

    private ImageView icon(int icon, int color) {
        ImageView image = new ImageView(context);
        image.setImageResource(icon);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageTintList(ColorStateList.valueOf(color));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private RippleDrawable touch(int radius) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(0x2099d6e8), null, mask);
    }

    private TextView text(String label, int size, int color, int weight) {
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setIncludeFontPadding(false);
        text.setTypeface(ConceptTypography.weight(family, weight));
        return text;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout line() {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
