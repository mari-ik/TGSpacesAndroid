package dev.enodia.spaces.ui.identity;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import dev.enodia.spaces.ui.gifts.GiftArtworkView;

public final class IdentityMark {
    public interface Artwork {
        Drawable drawable(String key);
    }

    private IdentityMark() {}

    public static View avatar(Context context, IdentityPresentation person, Artwork art, int size) {
        return avatar(context, person, art, size, null, null);
    }

    public static View avatar(Context context, IdentityPresentation person, Artwork art, int size,
                              String giftTitle, Runnable openGift) {
        return avatar(context, person, art, size, giftTitle, openGift, false);
    }

    public static View profileAvatar(Context context, IdentityPresentation person, Artwork art, int size,
                                     String giftTitle, Runnable openGift) {
        return avatar(context, person, art, size, giftTitle, openGift, true);
    }

    private static View avatar(Context context, IdentityPresentation person, Artwork art, int size,
                               String giftTitle, Runnable openGift, boolean reserveGiftSpace) {
        FrameLayout frame = new FrameLayout(context);
        ImageView gift = image(context, art, person.avatarGift, ImageView.ScaleType.FIT_CENTER);
        float sideOffset = reserveGiftSpace ? .28f : .23f;
        float bottomOffset = reserveGiftSpace ? .025f : .08f;
        int inset = gift == null ? 0 : dp(context, Math.round(size * sideOffset));
        int overhang = gift == null ? 0 : dp(context, Math.round(size * bottomOffset));
        int diameter = dp(context, size);
        int sideRoom = reserveGiftSpace ? inset : 0;
        int bottomRoom = reserveGiftSpace ? overhang : 0;
        frame.setLayoutParams(new ViewGroup.LayoutParams(diameter + 2 * sideRoom, diameter + bottomRoom));
        frame.setClipChildren(false);
        frame.setClipToPadding(false);
        FrameLayout.LayoutParams picturePosition = new FrameLayout.LayoutParams(diameter, diameter,
                Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        ImageView picture = image(context, art, person.photo, ImageView.ScaleType.CENTER_CROP);
        if (picture != null) {
            picture.setBackground(circle(person.tint));
            picture.setClipToOutline(true);
            frame.addView(picture, picturePosition);
        } else {
            TextView fallback = new TextView(context);
            fallback.setTextSize(size / 3f);
            fallback.setTextColor(0xfffafafa);
            fallback.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            fallback.setGravity(Gravity.CENTER);
            fallback.setBackground(circle(person.tint));
            if (!person.name.isEmpty()) {
                fallback.setText(person.name.substring(0, person.name.offsetByCodePoints(0, 1)));
            }
            frame.addView(fallback, picturePosition);
        }
        if (gift != null) {
            float giftScale = reserveGiftSpace ? .60f : .68f;
            int width = dp(context, Math.max(18, Math.round(size * giftScale)));
            FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(width, width,
                    Gravity.START | Gravity.BOTTOM);
            int centerOffset = reserveGiftSpace ? dp(context, Math.round(size * .04f)) : 0;
            position.setMarginStart(sideRoom - inset + centerOffset);
            position.bottomMargin = bottomRoom - overhang + centerOffset;
            giftAction(gift, giftTitle, openGift);
            frame.addView(gift, position);
        }
        frame.setContentDescription(person.name);
        return frame;
    }

    /**
     * With a centered layout, the extra width is reserved on both sides of the name.
     * The center of the text stays aligned with the avatar when a gift is added.
     */
    public static View name(Context context, IdentityPresentation person, Artwork art, float size,
                            int foreground, boolean centered) {
        return name(context, person, art, size, foreground, centered, null, null);
    }

    public static View name(Context context, IdentityPresentation person, Artwork art, float size,
                            int foreground, boolean centered, String giftTitle, Runnable openGift) {
        return name(context, person, art, size, foreground, centered, Math.round(size + 3), giftTitle, openGift);
    }

    public static View profileName(Context context, IdentityPresentation person, Artwork art, float size,
                                   int foreground, String giftTitle, Runnable openGift) {
        return name(context, person, art, size, foreground, true, 34, giftTitle, openGift);
    }

    private static View name(Context context, IdentityPresentation person, Artwork art, float size,
                             int foreground, boolean centered, int giftSize, String giftTitle, Runnable openGift) {
        TextView text = new TextView(context);
        text.setText(person.name);
        text.setTextColor(foreground);
        text.setTextSize(size);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setMaxLines(centered ? 2 : 1);
        text.setEllipsize(TextUtils.TruncateAt.END);
        if (centered) {
            text.setGravity(Gravity.CENTER);
        }

        ImageView gift = image(context, art, person.nameGift, ImageView.ScaleType.FIT_CENTER);
        boolean showEmoji = gift == null && person.nameGift.isEmpty() && !person.emojiStatus.isEmpty();
        int markWidth = gift != null ? dp(context, giftSize)
                : showEmoji ? dp(context, Math.round(size)) : 0;
        int gap = markWidth == 0 ? 0 : dp(context, 5);
        int reserved = (markWidth + gap) * (centered ? 2 : 1);
        LinearLayout row = new LinearLayout(context) {
            private int maximum = -1;

            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int available = View.MeasureSpec.getMode(widthMeasureSpec) == View.MeasureSpec.UNSPECIFIED
                        ? Integer.MAX_VALUE : Math.max(0, View.MeasureSpec.getSize(widthMeasureSpec) - reserved);
                if (maximum != available) {
                    maximum = available;
                    text.setMaxWidth(available);
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };
        row.setGravity((centered ? Gravity.CENTER_HORIZONTAL : Gravity.START) | Gravity.CENTER_VERTICAL);
        if (centered && markWidth != 0) {
            row.addView(new Space(context), new LinearLayout.LayoutParams(markWidth + gap, 1));
        }
        row.addView(text, new LinearLayout.LayoutParams(-2, -2));
        if (gift != null || showEmoji) {
            View mark;
            if (gift != null) {
                mark = gift;
                giftAction(mark, giftTitle, openGift);
            } else {
                TextView status = new TextView(context);
                status.setText(person.emojiStatus);
                status.setTextSize(size * .73f);
                status.setGravity(Gravity.CENTER);
                mark = status;
                mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            LinearLayout.LayoutParams parameters = new LinearLayout.LayoutParams(markWidth, markWidth);
            parameters.setMarginStart(gap);
            row.addView(mark, parameters);
        }
        return row;
    }

    private static void giftAction(View gift, String title, Runnable action) {
        if (action != null) {
            gift.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            gift.setContentDescription(title);
            gift.setOnClickListener(view -> action.run());
        }
    }

    private static ImageView image(Context context, Artwork artwork, String key, ImageView.ScaleType scale) {
        if (key.isEmpty()) {
            return null;
        }
        Drawable drawable = artwork.drawable(key);
        if (drawable == null) {
            return null;
        }
        ImageView image = new GiftArtworkView(context);
        image.setImageDrawable(drawable);
        image.setScaleType(scale);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private static GradientDrawable circle(int color) {
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(color);
        return background;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
