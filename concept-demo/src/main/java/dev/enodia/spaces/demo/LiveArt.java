package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.BlendMode;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.RadialGradient;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

final class LiveArt extends FrameLayout {
    private final ImageView art;
    private final ImageView blur;
    private final View frost;
    private final View shade;
    private final View vignette;
    private final String format;
    private final boolean cinematic;
    private final boolean thought;
    private final boolean frosted;
    private final float focalPoint;
    private float captionTop;

    LiveArt(Context context, FeedData.Post post, int page, Drawable cover) {
        super(context);
        format = post.format;
        cinematic = "cinematic".equals(post.presentation);
        thought = LiveContent.isThought(post);
        frosted = !("update".equals(format) || "perspectives".equals(format) || "collection".equals(format) && page == 0);
        focalPoint = "update".equals(format) ? .42f : "perspectives".equals(format) ? .25f : .35f;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        art = artwork(context, cover);
        addView(art, new LayoutParams(-1, -1));
        if ("update".equals(format)) {
            ColorMatrix brightness = new ColorMatrix();
            brightness.setScale(.85f, .85f, .85f, 1f);
            art.setColorFilter(new ColorMatrixColorFilter(brightness));
        }
        Drawable.ConstantState source = cover.getConstantState();
        blur = frosted && !cinematic && Build.VERSION.SDK_INT >= 31 && source != null
                ? artwork(context, source.newDrawable(getResources())) : null;
        if (blur != null) {
            addView(blur, new LayoutParams(-1, -1));
        }
        shade = new View(context);
        addView(shade, new LayoutParams(-1, -1));
        vignette = new View(context);
        addView(vignette, new LayoutParams(-1, -1));
        frost = new View(context);
        if (frosted) {
            addView(frost, new LayoutParams(-1, -1));
        }
    }

    private ImageView artwork(Context context, Drawable image) {
        ImageView view = new ImageView(context);
        view.setImageDrawable(image);
        view.setScaleType(ImageView.ScaleType.MATRIX);
        return view;
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width <= 0 || height <= 0) {
            return;
        }
        int originalWidth = art.getDrawable().getIntrinsicWidth();
        int originalHeight = art.getDrawable().getIntrinsicHeight();
        if (originalWidth > 0 && originalHeight > 0) {
            float scale = Math.max((float) width / originalWidth, (float) height / originalHeight);
            Matrix matrix = new Matrix();
            matrix.setScale(scale, scale);
            matrix.postTranslate((width - originalWidth * scale) * .5f, (height - originalHeight * scale) * focalPoint);
            art.setImageMatrix(matrix);
            if (blur != null) {
                blur.setImageMatrix(matrix);
            }
        }
        if ("update".equals(format)) {
            gradient(shade, 0, height, new int[] {0x2606121a, 0x0006121a, 0x1206121a, 0x9906121a, 0xeb06121a},
                    new float[] {0, .32f, .51f, .69f, 1});
            radial(width / 2f, height * .33f, Math.max(width, height) * .66f, 0x3506121a, .3f);
        } else if ("event".equals(format)) {
            gradient(shade, 0, height, new int[] {0x55050b0e, 0x00080d10, 0x40080d10, 0xd9080d10, 0xf2080d10},
                    new float[] {0, .25f, .42f, .65f, 1});
        } else if ("guide".equals(format) || "serial".equals(format)) {
            gradient(shade, 0, height, new int[] {0x55000000, 0x00080d10, 0x00080d10, 0x80080d10, 0xdf080d10},
                    new float[] {0, .22f, .43f, .68f, 1});
        } else if (thought && !cinematic) {
            gradient(shade, 0, height, new int[] {0x55000000, 0x000b1114, 0x700b1114, 0xe00b1114},
                    new float[] {0, .22f, .46f, .85f});
            radial(width / 2f, height / 2f, Math.max(width, height) * .65f, 0x66000000, .2f);
        } else if (!cinematic) {
            gradient(shade, 0, height, new int[] {0x50071016, 0x00071016, 0x00071016}, new float[] {0, .25f, 1});
        }
        if (captionTop == 0) {
            captionTop = height * .57f;
        }
        drawFrost(captionTop);
    }

    void alignWithCaption(float top) {
        if (Math.abs(captionTop - top) >= 1) {
            captionTop = top;
            drawFrost(top);
        }
    }

    private void drawFrost(float top) {
        if (!frosted || getHeight() <= 0) {
            return;
        }
        float feather = LiveMetrics.pixels(getContext(), 144);
        float start = top - feather;
        gradient(frost, start, Math.max(top + 1, getHeight()),
                cinematic ? new int[] {0x00070b12, 0x33070b12} : new int[] {0x0009111b, 0x1209111b, 0x8a09111b},
                cinematic ? new float[] {0, 1} : new float[] {0, .48f, 1});
        if (blur != null && Build.VERSION.SDK_INT >= 31) {
            float radius = Math.max(1, LiveMetrics.pixels(getContext(), 3));
            LinearGradient mask = new LinearGradient(0, start, 0, top, new int[] {Color.TRANSPARENT, 0x99000000, Color.BLACK},
                    new float[] {0, .65f, 1}, Shader.TileMode.CLAMP);
            blur.setRenderEffect(RenderEffect.createBlendModeEffect(
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP),
                    RenderEffect.createShaderEffect(mask), BlendMode.DST_IN));
        }
    }

    private void gradient(View view, float start, float end, int[] colors, float[] stops) {
        view.setBackground(new android.graphics.drawable.ShapeDrawable() {
            @Override
            protected void onBoundsChange(android.graphics.Rect bounds) {
                super.onBoundsChange(bounds);
                getPaint().setShader(new LinearGradient(0, start, 0, end, colors, stops, Shader.TileMode.CLAMP));
            }
        });
    }

    private void radial(float x, float y, float radius, int color, float inner) {
        vignette.setBackground(new android.graphics.drawable.ShapeDrawable() {
            @Override
            protected void onBoundsChange(android.graphics.Rect bounds) {
                super.onBoundsChange(bounds);
                getPaint().setShader(new RadialGradient(x, y, radius,
                        new int[] {Color.TRANSPARENT, Color.TRANSPARENT, color}, new float[] {0, inner, 1}, Shader.TileMode.CLAMP));
            }
        });
    }
}
