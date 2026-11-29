package dev.enodia.spaces.ui.messaging;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.GradientDrawable.Orientation;
import android.util.LruCache;

import java.util.Locale;

import dev.enodia.spaces.ui.R;

public final class ChatAppearance {
    public enum Palette {
        SAND(0xfff7c65b, 0xffe8aaa9, 0xffb487cd, 0xff7475ee, 0xffa24b97, 0xff6c51be),
        ICE(0xff74dfd2, 0xffa1d8f2, 0xffa29ddb, 0xff648ae8, 0xff3675aa, 0xff685cc1),
        OCEAN(0xff67c8ed, 0xffa7baf5, 0xff7abacb, 0xff737de7, 0xff416fb7, 0xff6c58bc),
        LAVENDER(0xffd0a4f4, 0xffe8b2d0, 0xffa9a1de, 0xff7b83ed, 0xff9e4ea9, 0xff6f5dc1),
        SAGE(0xffc5db86, 0xff9cd9b8, 0xff8fb7c0, 0xff54b9a9, 0xff2b7262, 0xff2e7486),
        DAWN(0xfff3bb8c, 0xffefacba, 0xffc692c7, 0xff9985df, 0xffb1527d, 0xff8154b7);

        final int topLeft, topRight, bottomLeft, bottomRight, ownTop, ownBottom;

        Palette(int topLeft, int topRight, int bottomLeft, int bottomRight, int ownTop, int ownBottom) {
            this.topLeft = topLeft;
            this.topRight = topRight;
            this.bottomLeft = bottomLeft;
            this.bottomRight = bottomRight;
            this.ownTop = ownTop;
            this.ownBottom = ownBottom;
        }

        public static Palette fromKey(String key) {
            try {
                return valueOf(key.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                return SAND;
            }
        }
    }

    public static Drawable wallpaper(Context context, Palette palette) {
        return new Wallpaper(context, palette);
    }

    public static Drawable bubble(Context context, Palette palette, boolean own) {
        GradientDrawable shape = own
                ? new GradientDrawable(Orientation.TOP_BOTTOM, new int[]{palette.ownTop, palette.ownBottom})
                : new GradientDrawable();
        if (!own) {
            shape.setColor(0xf0191c1f);
        }
        float round = dp(context, 13);
        float tail = dp(context, 2);
        float left = own ? round : tail;
        float right = own ? tail : round;
        shape.setCornerRadii(new float[]{round, round, round, round, right, right, left, left});
        return shape;
    }

    public static Drawable floating(Context context) {
        return glass(context, 0x852a2d31, 0x75191c1f);
    }

    public static Drawable composer(Context context) {
        return glass(context, 0xea2b3035, 0xe91c2024);
    }

    private static Drawable glass(Context context, int top, int bottom) {
        GradientDrawable shape = new GradientDrawable(Orientation.TL_BR, new int[]{top, bottom});
        shape.setCornerRadius(dp(context, 32));
        shape.setStroke(Math.max(1, (int) dp(context, .5f)), 0x20e8ecee);
        return shape;
    }

    private static float dp(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    private static final class Wallpaper extends Drawable {
        private static final int BASE = 0xff050608;
        private static final int MAX_FRAME_PIXELS = 5_000_000;
        private static final int FRAME_CACHE_BYTES = 40 * 1024 * 1024;
        private static final int STANDARD_MASK_WIDTH = 1320;
        private static final LruCache<String, Bitmap> rendered = new LruCache<String, Bitmap>(FRAME_CACHE_BYTES) {
            @Override
            protected int sizeOf(String key, Bitmap bitmap) {
                return bitmap.getAllocationByteCount();
            }
        };
        private static Bitmap standardMask;
        private static Bitmap denseMask;

        private final Context context;
        private final Palette palette;
        private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private String frameKey;
        private int frameWidth;
        private int frameHeight;
        private int tileWidth;

        Wallpaper(Context context, Palette palette) {
            this.context = context;
            this.palette = palette;
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            if (bounds.isEmpty()) {
                frameKey = null;
                return;
            }
            double pixels = (double) bounds.width() * bounds.height();
            double scale = Math.min(1d, Math.sqrt(MAX_FRAME_PIXELS / pixels));
            frameWidth = Math.max(1, Math.min(MAX_FRAME_PIXELS, (int) (bounds.width() * scale)));
            frameHeight = Math.max(1, Math.min(MAX_FRAME_PIXELS / frameWidth, (int) (bounds.height() * scale)));
            tileWidth = Math.max(1, (int) Math.round(dp(context, 660) * scale));
            frameKey = palette.name() + ":" + frameWidth + ":" + frameHeight + ":" + tileWidth;
        }

        @Override
        public void draw(Canvas canvas) {
            if (frameKey == null) {
                return;
            }
            Bitmap frame = rendered.get(frameKey);
            if (frame == null) {
                frame = render(frameWidth, frameHeight, tileWidth);
                rendered.put(frameKey, frame);
            }
            canvas.drawBitmap(frame, null, getBounds(), bitmapPaint);
        }

        private Bitmap render(int width, int height, int tileWidth) {
            Bitmap patternMask = maskFor(context, tileWidth);
            Bitmap card = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(card);
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            canvas.drawColor(BASE);
            int field = canvas.saveLayerAlpha(0, 0, width, height, 4);
            drawField(canvas, paint, width, height, 255);
            canvas.restoreToCount(field);

            int pattern = canvas.saveLayer(0, 0, width, height, null);
            drawField(canvas, paint, width, height, 209);
            drawCorner(canvas, paint, width, height, width, height, palette.bottomRight, .48f);
            drawCorner(canvas, paint, width, height, 0, height, palette.bottomLeft, .48f);
            drawCorner(canvas, paint, width, height, width, 0, palette.topRight, .48f);
            drawCorner(canvas, paint, width, height, 0, 0, palette.topLeft, .48f);

            paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            draw(canvas, paint, width, height, diagonal(width, height, false,
                    new int[]{0x85000000, 0x5c000000, 0x5c000000, 0x85000000}, new float[]{0f, .22f, .78f, 1f}));
            BitmapShader mask = new BitmapShader(patternMask, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            float tileScale = tileWidth / (float) patternMask.getWidth();
            Matrix tile = new Matrix();
            tile.setScale(tileScale, tileScale);
            mask.setLocalMatrix(tile);
            draw(canvas, paint, width, height, mask);
            canvas.restoreToCount(pattern);
            return card;
        }

        private static Bitmap maskFor(Context context, int tileWidth) {
            boolean dense = tileWidth > STANDARD_MASK_WIDTH;
            Bitmap mask = dense ? denseMask : standardMask;
            if (mask == null) {
                int resource = dense ? R.drawable.chat_wallpaper_mask_4x : R.drawable.chat_wallpaper_mask;
                Bitmap original = BitmapFactory.decodeResource(context.getResources(), resource);
                mask = original.extractAlpha();
                original.recycle();
                if (dense) {
                    denseMask = mask;
                } else {
                    standardMask = mask;
                }
            }
            return mask;
        }

        private void drawField(Canvas canvas, Paint paint, int width, int height, int opacity) {
            draw(canvas, paint, width, height, diagonal(width, height, true,
                    new int[]{alpha(palette.topRight, opacity), alpha(palette.bottomLeft, opacity)}, null));
            drawCorner(canvas, paint, width, height, width, height, alpha(palette.bottomRight, opacity), .72f);
            drawCorner(canvas, paint, width, height, 0, 0, alpha(palette.topLeft, opacity), .72f);
        }

        private static int alpha(int color, int alpha) {
            return color & 0x00ffffff | alpha << 24;
        }

        private static LinearGradient diagonal(int width, int height, boolean fromRight, int[] colors, float[] stops) {
            float x = width / 2f;
            float y = height / 2f;
            float shift = (width + height) / 4f;
            return new LinearGradient(x + (fromRight ? shift : -shift), y - shift,
                    x + (fromRight ? -shift : shift), y + shift, colors, stops, Shader.TileMode.CLAMP);
        }

        private static void drawCorner(Canvas canvas, Paint paint, int width, int height,
                                       int x, int y, int color, float stop) {
            RadialGradient shader = new RadialGradient(0, 0, 1, new int[]{color, alpha(color, 0)},
                    new float[]{0, stop}, Shader.TileMode.CLAMP);
            Matrix ellipse = new Matrix();
            ellipse.setScale(width * 1.4142136f, height * 1.4142136f);
            ellipse.postTranslate(x, y);
            shader.setLocalMatrix(ellipse);
            draw(canvas, paint, width, height, shader);
        }

        private static void draw(Canvas canvas, Paint paint, int width, int height, Shader shader) {
            paint.setShader(shader);
            canvas.drawRect(0, 0, width, height, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            bitmapPaint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            bitmapPaint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return bitmapPaint.getAlpha() == 255 ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
        }
    }

    private ChatAppearance() {}
}
