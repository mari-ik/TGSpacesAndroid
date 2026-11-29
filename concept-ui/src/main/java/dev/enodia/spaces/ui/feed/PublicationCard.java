package dev.enodia.spaces.ui.feed;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;

public final class PublicationCard {
    public static final class Photo {
        private final Drawable drawable;
        private final String description;
        private final Runnable open;

        public Photo(Drawable drawable, String description, Runnable open) {
            this.drawable = drawable;
            this.description = description;
            this.open = open;
        }
    }

    public static View create(Context context, View source, String title, String subtitle, String excerpt,
                              Drawable cover, List<Photo> photos, int background, int primary, int secondary,
                              Runnable open, View actions) {
        return create(context, source, title, subtitle, excerpt, cover, photos, background, primary, secondary,
                open, actions, null, 4, false, false, null);
    }

    public static View createWall(Context context, View source, String title, String subtitle, String excerpt,
                                  Drawable cover, List<Photo> photos, int background, int primary, int secondary,
                                  Runnable open, View actions, Typeface quoteTypeface, boolean thought) {
        return create(context, source, title, subtitle, excerpt, cover, photos, background, primary, secondary,
                open, actions, quoteTypeface, 0, true, thought, null);
    }

    public static View createFormattedWall(Context context, View source, Drawable cover, View formatContent,
                                           int background, Runnable open, View actions) {
        return create(context, source, "", "", "", cover, Collections.emptyList(), background, 0, 0,
                open, actions, null, 0, true, false, formatContent);
    }

    private static View create(Context context, View source, String title, String subtitle, String excerpt,
                               Drawable cover, List<Photo> photos, int background, int primary, int secondary,
                               Runnable open, View actions, Typeface quoteTypeface, int excerptLines, boolean wall,
                               boolean thought, View formatContent) {
        LinearLayout panel = column(context);
        GradientDrawable surface = wall ? wallSurface(context, background) : new GradientDrawable();
        if (!wall) {
            surface.setColor(background);
            surface.setCornerRadius(dp(context, 18));
        }
        panel.setBackground(surface);
        panel.setClipToOutline(true);
        if (source != null) {
            panel.addView(source, new LinearLayout.LayoutParams(-1, -2));
        }

        LinearLayout preview = column(context);
        GradientDrawable touch = new GradientDrawable();
        touch.setColor(Color.WHITE);
        preview.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22ffffff), null, touch));
        preview.setFocusable(true);
        preview.setOnClickListener(view -> open.run());
        if (cover != null) {
            ImageView artwork = formatContent == null ? new ImageView(context) : croppedArtwork(context, .32f);
            artwork.setImageDrawable(cover);
            artwork.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams artworkSize;
            if (formatContent == null) {
                artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
                artworkSize = new LinearLayout.LayoutParams(-1, dp(context, 190));
            } else {
                GradientDrawable mask = new GradientDrawable();
                mask.setColor(background);
                mask.setCornerRadius(dp(context, 9));
                artwork.setBackground(mask);
                artwork.setClipToOutline(true);
                // .publication-cover: 175 CSS pixels at the approved 0.70 mobile scale.
                artworkSize = new LinearLayout.LayoutParams(-1, dp(context, 123));
                artworkSize.setMargins(dp(context, 10), dp(context, 4), dp(context, 10), 0);
            }
            preview.addView(artwork, artworkSize);
        }
        if (formatContent != null) {
            formatContent.setPadding(dp(context, 12), dp(context, cover == null ? 6 : 10),
                    dp(context, 12), dp(context, 12));
            preview.addView(formatContent, new LinearLayout.LayoutParams(-1, -2));
        } else if (!title.isEmpty() || !subtitle.isEmpty() || !excerpt.isEmpty()) {
            LinearLayout copy = copy(context, title, subtitle, excerpt, primary, secondary,
                    quoteTypeface, excerptLines, wall, thought);
            int top = cover != null ? 12 : wall && quoteTypeface != null ? 10 : 6;
            int bottom = wall && quoteTypeface != null ? 13 : 10;
            copy.setPadding(dp(context, 12), dp(context, top), dp(context, 12), dp(context, bottom));
            preview.addView(copy, new LinearLayout.LayoutParams(-1, -2));
        }
        if (!photos.isEmpty()) {
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
            int inset = dp(context, wall ? 10 : 12);
            position.setMargins(inset, 0, inset, dp(context, 7));
            preview.addView(photoStrip(context, photos, background, wall, thought), position);
        }
        panel.addView(preview, new LinearLayout.LayoutParams(-1, -2));
        if (actions != null) {
            LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(-1, -2);
            placement.setMargins(dp(context, 10), 0, dp(context, 10), dp(context, 8));
            panel.addView(actions, placement);
        }
        return panel;
    }

    public static GradientDrawable wallSurface(Context context, int background) {
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{glassTone(background, 0xff25292d, .82f, 158),
                        glassTone(background, 0xff191c1f, .92f, 140)});
        glass.setCornerRadius(dp(context, 18));
        glass.setStroke(dp(context, 1), 0x0de8ecee);
        return glass;
    }

    private static int glassTone(int base, int color, float weight, int alpha) {
        return Color.argb(alpha,
                Math.round(Color.red(base) * (1 - weight) + Color.red(color) * weight),
                Math.round(Color.green(base) * (1 - weight) + Color.green(color) * weight),
                Math.round(Color.blue(base) * (1 - weight) + Color.blue(color) * weight));
    }

    public static LinearLayout copy(Context context, String title, String format, String body,
                                    int primary, int secondary, Typeface quoteTypeface, int maxBodyLines) {
        return copy(context, title, format, body, primary, secondary, quoteTypeface, maxBodyLines, true, false);
    }

    private static LinearLayout copy(Context context, String title, String format, String body,
                                     int primary, int secondary, Typeface quoteTypeface, int maxBodyLines,
                                     boolean wall, boolean thought) {
        LinearLayout copy = column(context);
        if (quoteTypeface != null) {
            copy.setGravity(Gravity.CENTER_HORIZONTAL);
        }
        if (!format.isEmpty()) {
            TextView chip = text(context, format, 11, secondary, true);
            GradientDrawable label = new GradientDrawable();
            label.setColor((secondary & 0x00ffffff) | 0x23000000);
            label.setCornerRadius(dp(context, 11));
            chip.setBackground(label);
            chip.setPadding(dp(context, 7), dp(context, 3), dp(context, 7), dp(context, 3));
            copy.addView(chip, new LinearLayout.LayoutParams(-2, -2));
        }
        if (!title.isEmpty()) {
            int headingSize = quoteTypeface == null ? (wall ? 17 : 19) : (wall ? 24 : 29);
            TextView heading = text(context, title, headingSize, primary, true);
            heading.setLineSpacing(0, wall ? 1.12f : 1.17f);
            if (quoteTypeface != null) {
                heading.setTypeface(quoteTypeface);
                heading.setGravity(Gravity.CENTER);
            }
            if (thought) {
                heading.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED);
            }
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                heading.setAccessibilityHeading(true);
            }
            addCopyLine(copy, heading, 7);
        }
        if (!body.isEmpty() && !body.equals(title)) {
            int bodySize = quoteTypeface == null ? (wall ? 14 : 16) : (wall ? 13 : 14);
            TextView text = text(context, body, bodySize, quoteTypeface == null ? primary : secondary, false);
            text.setLineSpacing(0, wall ? 1.30f : 1.42f);
            if (quoteTypeface != null) {
                text.setGravity(Gravity.CENTER);
            }
            if (thought && quoteTypeface != null) {
                text.setTypeface(quoteTypeface);
            }
            if (maxBodyLines > 0) {
                text.setMaxLines(maxBodyLines);
                text.setEllipsize(TextUtils.TruncateAt.END);
            }
            addCopyLine(copy, text, 7);
        }
        return copy;
    }

    private static void addCopyLine(LinearLayout copy, TextView text, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = copy.getChildCount() == 0 ? 0 : dp(copy.getContext(), gap);
        copy.addView(text, params);
    }

    public static View photoStrip(Context context, List<Photo> photos, int background) {
        return photoStrip(context, photos, background, false, false);
    }

    private static View photoStrip(Context context, List<Photo> photos, int background, boolean wall,
                                   boolean thought) {
        boolean solo = photos.size() == 1;
        // The web thought uses 215 CSS pixels at the approved 0.70 mobile scale.
        int onePhotoHeight = thought ? 150 : wall ? 180 : 174;
        int photoHeight = solo ? onePhotoHeight : 105;
        LinearLayout strip = new LinearLayout(context);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setClipToOutline(true);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(background);
        mask.setCornerRadius(dp(context, wall ? 11 : 8));
        strip.setBackground(mask);
        for (Photo photo : photos) {
            ImageView item = wall && solo ? croppedArtwork(context, 0) : new ImageView(context);
            item.setImageDrawable(photo.drawable);
            if (!wall || !solo) {
                item.setScaleType(ImageView.ScaleType.CENTER_CROP);
            }
            item.setContentDescription(photo.description);
            item.setFocusable(true);
            item.setOnClickListener(view -> photo.open.run());
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0,
                    dp(context, photoHeight), 1f);
            if (strip.getChildCount() > 0) {
                size.setMarginStart(dp(context, 3));
            }
            strip.addView(item, size);
        }
        return strip;
    }

    private static ImageView croppedArtwork(Context context, float verticalFocus) {
        ImageView image = new ImageView(context) {
            @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
                super.onSizeChanged(width, height, oldWidth, oldHeight);
                Drawable photo = getDrawable();
                if (photo == null || width == 0 || height == 0 || photo.getIntrinsicWidth() <= 0
                        || photo.getIntrinsicHeight() <= 0) {
                    return;
                }
                float scale = Math.max(width / (float) photo.getIntrinsicWidth(),
                        height / (float) photo.getIntrinsicHeight());
                Matrix crop = new Matrix();
                crop.setScale(scale, scale);
                float scaledHeight = photo.getIntrinsicHeight() * scale;
                // Wide covers center on the upper part of a portrait, while wall photos stay top-aligned.
                float top = Math.min(0, Math.max(height - scaledHeight, height / 2f - scaledHeight * verticalFocus));
                crop.postTranslate((width - photo.getIntrinsicWidth() * scale) / 2f, top);
                setImageMatrix(crop);
            }
        };
        image.setScaleType(ImageView.ScaleType.MATRIX);
        return image;
    }

    private static LinearLayout column(Context context) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private static TextView text(Context context, String copy, int size, int color, boolean bold) {
        TextView label = new TextView(context);
        label.setText(copy);
        label.setIncludeFontPadding(false);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) {
            label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return label;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private PublicationCard() {}
}
