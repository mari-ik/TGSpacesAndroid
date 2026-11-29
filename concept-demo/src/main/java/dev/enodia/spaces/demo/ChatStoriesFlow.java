package dev.enodia.spaces.demo;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.messaging.MessagingViews;

/** Avatar shortcuts and the restorable offline story viewer. */
final class ChatStoriesFlow {
    private static final int CANVAS = 0xff111315;
    private static final int TEXT = 0xffe8ecee;
    private static final int SHEET = 0xff1b1e22;

    static final class Item {
        final MessagingData.Story story;
        final IdentityPresentation publisher;

        Item(MessagingData.Story story, IdentityPresentation publisher) {
            this.story = story;
            this.publisher = publisher;
        }
    }

    private final Context context;

    ChatStoriesFlow(Context context) {
        this.context = context;
    }

    View avatarStrip(IdentityPresentation active, Consumer<View> chooseProfile,
                     List<Item> shortcuts, Consumer<Item> open) {
        return avatarStrip(active, chooseProfile, shortcuts, open, null, null, null);
    }

    MessagingViews.StoryStrip collapsingAvatarStrip(IdentityPresentation active, Consumer<View> chooseProfile,
                                                     List<Item> shortcuts, Consumer<Item> open) {
        List<View> large = new ArrayList<>(3);
        List<View> small = new ArrayList<>(3);
        List<View> details = new ArrayList<>();
        View expanded = avatarStrip(active, chooseProfile, shortcuts, open, large, small, details);
        return new MessagingViews.StoryStrip(expanded, large, small, details);
    }

    private View avatarStrip(IdentityPresentation active, Consumer<View> chooseProfile,
                             List<Item> shortcuts, Consumer<Item> open, List<View> large,
                             List<View> small, List<View> details) {
        HorizontalScrollView strip = new HorizontalScrollView(context);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setClipToPadding(false);
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.BOTTOM);
        row.setPadding(dp(1), dp(5), dp(9), dp(7));

        LinearLayout selection = tile(active.name, 74);
        FrameLayout activeMark = new FrameLayout(context);
        activeMark.addView(mark(active), new FrameLayout.LayoutParams(dp(63), dp(63), Gravity.CENTER));
        ImageView chevron = new ImageView(context);
        chevron.setImageResource(R.drawable.space_ui_down);
        chevron.setColorFilter(TEXT);
        GradientDrawable glass = shape(new int[]{0x782e3235, 0x8b181b1e}, 12);
        glass.setStroke(dp(1), 0x32e8ecee);
        chevron.setBackground(glass);
        chevron.setPadding(dp(5), dp(5), dp(5), dp(5));
        FrameLayout.LayoutParams arrow = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.END | Gravity.BOTTOM);
        activeMark.addView(chevron, arrow);
        selection.addView(activeMark, 0, new LinearLayout.LayoutParams(dp(65), dp(65)));
        click(selection, context.getString(R.string.messaging_story_profile, active.name),
                () -> chooseProfile.accept(selection));
        row.addView(selection);
        if (large != null) {
            large.add(activeMark);
            small.add(mark(active));
            details.add(chevron);
            details.add(selection.getChildAt(1));
        }

        for (Item item : shortcuts) {
            int cut = item.publisher.name.indexOf(' ');
            String label = item.story.space || cut < 0 ? item.publisher.name : item.publisher.name.substring(0, cut);
            LinearLayout tile = tile(label, item.story.space ? 59 : 48);
            View avatar = storyMark(item.publisher);
            tile.addView(avatar, 0, new LinearLayout.LayoutParams(dp(48), dp(48)));
            int action = item.story.space ? R.string.messaging_shortcut_space : R.string.messaging_shortcut_profile;
            click(tile, context.getString(action, item.publisher.name), () -> open.accept(item));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
            size.setMarginStart(dp(3));
            row.addView(tile, size);
            if (large != null) {
                if (large.size() < 3) {
                    large.add(avatar);
                    small.add(storyMark(item.publisher));
                    details.add(tile.getChildAt(1));
                } else {
                    details.add(tile);
                }
            }
        }
        strip.addView(row, new HorizontalScrollView.LayoutParams(-2, -2));
        return strip;
    }

    Dialog viewer(List<Item> stories, int first, Consumer<Item> visited) {
        Dialog sheet = new Dialog(context);
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        sheet.setCanceledOnTouchOutside(true);
        Window window = sheet.getWindow();
        if (window != null) {
            window.setGravity(Gravity.CENTER);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        sheet.setOnShowListener(dialog -> {
            Window shown = sheet.getWindow();
            if (shown != null) {
                int width = context.getResources().getConfiguration().screenWidthDp - 24;
                shown.setLayout(dp(Math.min(410, width)), -2);
            }
        });
        render(sheet, stories, first, visited);
        return sheet;
    }

    private void render(Dialog sheet, List<Item> stories, int index, Consumer<Item> visited) {
        Item item = stories.get(index);
        visited.accept(item);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(12), dp(14), dp(14));
        content.setBackground(shape(SHEET, 23));
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(item.publisher.name, 16, TEXT, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView close = new ImageView(context);
        close.setImageResource(dev.enodia.spaces.ui.R.drawable.concept_popup_close);
        close.setColorFilter(TEXT);
        close.setPadding(dp(12), dp(12), dp(12), dp(12));
        close.setBackground(shape(0x22e8ecee, 20));
        click(close, context.getString(R.string.close), sheet::dismiss);
        header.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout.LayoutParams headerSize = new LinearLayout.LayoutParams(-1, -2);
        headerSize.bottomMargin = dp(7);
        content.addView(header, headerSize);

        FrameLayout photo = new FrameLayout(context);
        photo.setBackground(shape(CANVAS, 16));
        photo.setClipToOutline(true);
        ImageView full = new ImageView(context);
        full.setImageDrawable(IdentityData.drawable(context, item.story.image));
        full.setScaleType(ImageView.ScaleType.CENTER_CROP);
        full.setContentDescription(storyLabel(item));
        photo.addView(full, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout caption = new LinearLayout(context);
        caption.setOrientation(LinearLayout.VERTICAL);
        caption.setPadding(dp(17), dp(32), dp(17), dp(16));
        caption.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.TRANSPARENT, 0xcc000000}));
        caption.addView(text(item.story.time, 13, 0xffdce0e1, false));
        TextView body = text(item.story.text, 14, Color.WHITE, false);
        body.setPadding(0, dp(6), 0, 0);
        caption.addView(body);
        photo.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        photo.addView(progress(stories.size(), index), new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        Runnable previous = index == 0 ? () -> { } : () -> render(sheet, stories, index - 1, visited);
        Runnable next = index + 1 == stories.size() ? sheet::dismiss : () -> render(sheet, stories, index + 1, visited);
        storyGestures(photo, previous, next);
        int imageHeight = Math.min(480, Math.round(context.getResources().getConfiguration().screenHeightDp * .58f));
        content.addView(photo, new LinearLayout.LayoutParams(-1, dp(Math.max(120, imageHeight))));

        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.END);
        if (index > 0) {
            controls.addView(button(R.string.messaging_story_previous,
                    () -> render(sheet, stories, index - 1, visited)), new LinearLayout.LayoutParams(0, -2, 1));
        }
        controls.addView(button(index + 1 < stories.size() ? R.string.messaging_story_next : R.string.messaging_story_done,
                next),
                new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(controls, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        sheet.setContentView(scroll);
    }

    private View progress(int count, int current) {
        LinearLayout progress = new LinearLayout(context);
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        progress.setPadding(dp(9), dp(7), dp(9), 0);
        for (int index = 0; index < count; index++) {
            View step = new View(context);
            step.setBackground(shape(index <= current ? 0xf2ffffff : 0x55ffffff, 2));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, dp(2), 1f);
            if (index > 0) {
                size.setMarginStart(dp(3));
            }
            progress.addView(step, size);
        }
        return progress;
    }

    private void storyGestures(View photo, Runnable previous, Runnable next) {
        boolean rtl = photo.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        GestureDetector gestures = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) {
                return true;
            }

            @Override public boolean onSingleTapUp(MotionEvent event) {
                boolean before = rtl ? event.getX() > photo.getWidth() * .66f : event.getX() < photo.getWidth() * .34f;
                (before ? previous : next).run();
                return true;
            }

            @Override public boolean onFling(MotionEvent start, MotionEvent end, float velocityX, float velocityY) {
                if (start == null) {
                    return false;
                }
                float distance = end.getX() - start.getX();
                if (Math.abs(distance) < dp(36) || Math.abs(distance) < Math.abs(end.getY() - start.getY())) {
                    return false;
                }
                ((distance < 0) != rtl ? next : previous).run();
                return true;
            }
        });
        photo.setOnTouchListener((view, event) -> gestures.onTouchEvent(event));
    }

    private TextView button(int label, Runnable action) {
        TextView button = text(context.getString(label), 14, 0xff99d6e8, true);
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(46));
        button.setPadding(dp(5), dp(7), dp(5), dp(5));
        click(button, null, action);
        return button;
    }

    private LinearLayout tile(String title, int width) {
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setMinimumWidth(dp(width));
        TextView name = text(title, 11, TEXT, false);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams label = new LinearLayout.LayoutParams(dp(width), -2);
        label.topMargin = dp(4);
        tile.addView(name, label);
        return tile;
    }

    private View storyMark(IdentityPresentation publisher) {
        FrameLayout ring = new FrameLayout(context);
        GradientDrawable green = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff7ee563, 0xff27cf82, 0xff20bfa5});
        green.setShape(GradientDrawable.OVAL);
        ring.setBackground(green);
        ring.setPadding(dp(2), dp(2), dp(2), dp(2));
        ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);

        FrameLayout inset = new FrameLayout(context);
        GradientDrawable gap = new GradientDrawable();
        gap.setShape(GradientDrawable.OVAL);
        gap.setColor(CANVAS);
        inset.setBackground(gap);
        inset.setPadding(dp(1), dp(1), dp(1), dp(1));
        inset.addView(mark(publisher), new FrameLayout.LayoutParams(-1, -1));
        ring.addView(inset, new FrameLayout.LayoutParams(-1, -1));
        return ring;
    }

    private View mark(IdentityPresentation identity) {
        Drawable portrait = IdentityData.drawable(context, identity.photo);
        if (portrait == null) {
            String first = identity.name.isEmpty() ? "" : identity.name.substring(0, identity.name.offsetByCodePoints(0, 1));
            TextView letter = text(first, 17, TEXT, true);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(shape(identity.tint, 50));
            letter.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            return letter;
        }
        ImageView picture = new ImageView(context);
        picture.setImageDrawable(portrait);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        picture.setBackground(shape(CANVAS, 50));
        picture.setClipToOutline(true);
        picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return picture;
    }

    private String storyLabel(Item item) {
        return context.getString(R.string.messaging_story_title, item.publisher.name);
    }

    private void click(View target, String description, Runnable action) {
        target.setFocusable(true);
        if (description != null) {
            target.setContentDescription(description);
        }
        target.setOnClickListener(view -> action.run());
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setIncludeFontPadding(false);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return text;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private GradientDrawable shape(int[] colors, int radius) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
