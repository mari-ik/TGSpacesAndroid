package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ImageDecoder;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;

import java.io.IOException;
import java.io.InputStream;

final class LegendsArtwork {
    private static final String DIRECTORY = "gifts/legends/";

    private LegendsArtwork() { }

    static Drawable load(Context context, String key) {
        String name = key.substring("gift_".length()).replace('_', '-');
        boolean gif = "legends-throne".equals(name);
        String path = DIRECTORY + name + (gif ? ".gif" : ".webp");
        AssetManager assets = context.getAssets();
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                return ImageDecoder.decodeDrawable(ImageDecoder.createSource(assets, path));
            }
            if (gif) {
                try (InputStream input = assets.open(path)) {
                    Movie movie = Movie.decodeStream(input);
                    if (movie == null) {
                        throw new IOException("Invalid GIF");
                    }
                    return new GifFrames(movie);
                }
            }
            try (InputStream input = assets.open(DIRECTORY + "preview/" + name + ".webp")) {
                Bitmap bitmap = BitmapFactory.decodeStream(input);
                if (bitmap == null) {
                    throw new IOException("Invalid WebP preview");
                }
                return new BitmapDrawable(context.getResources(), bitmap);
            }
        } catch (IOException error) {
            throw new IllegalStateException("Bundled gift artwork is invalid: " + key, error);
        }
    }

    @SuppressWarnings("deprecation")
    private static final class GifFrames extends Drawable implements Animatable {
        private final Movie movie;
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Runnable nextFrame = this::invalidateSelf;
        private long startedAt;
        private boolean running;

        GifFrames(Movie movie) {
            this.movie = movie;
        }

        @Override public void draw(Canvas canvas) {
            long now = SystemClock.uptimeMillis();
            if (running) {
                movie.setTime((int) ((now - startedAt) % Math.max(1, movie.duration())));
            }
            Rect bounds = getBounds();
            int checkpoint = canvas.save();
            canvas.translate(bounds.left, bounds.top);
            canvas.scale(bounds.width() / (float) movie.width(), bounds.height() / (float) movie.height());
            movie.draw(canvas, 0, 0, paint);
            canvas.restoreToCount(checkpoint);
            if (running) {
                scheduleSelf(nextFrame, now + 32);
            }
        }

        @Override public void start() {
            if (!running) {
                startedAt = SystemClock.uptimeMillis();
                running = true;
                invalidateSelf();
            }
        }

        @Override public void stop() {
            running = false;
            unscheduleSelf(nextFrame);
        }

        @Override public boolean isRunning() { return running; }
        @Override public int getIntrinsicWidth() { return movie.width(); }
        @Override public int getIntrinsicHeight() { return movie.height(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    }
}
