package dev.enodia.spaces.ui.gifts;

import android.content.Context;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

public final class GiftArtworkView extends ImageView {
    public GiftArtworkView(Context context) {
        super(context);
    }

    @Override public void setImageDrawable(Drawable drawable) {
        Drawable previous = getDrawable();
        if (previous != drawable && previous instanceof Animatable) {
            ((Animatable) previous).stop();
        }
        super.setImageDrawable(drawable);
        updateAnimation();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateAnimation();
    }

    @Override protected void onDetachedFromWindow() {
        Drawable drawable = getDrawable();
        if (drawable instanceof Animatable) {
            ((Animatable) drawable).stop();
        }
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(View view, int visibility) {
        super.onVisibilityChanged(view, visibility);
        updateAnimation();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateAnimation();
    }

    private void updateAnimation() {
        Drawable drawable = getDrawable();
        if (drawable instanceof Animatable) {
            Animatable animation = (Animatable) drawable;
            if (isAttachedToWindow() && isShown() && getWindowVisibility() == VISIBLE) {
                animation.start();
            } else {
                animation.stop();
            }
        }
    }
}
