package dev.enodia.spaces.ui.gifts;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.enodia.spaces.ui.R;
import dev.enodia.spaces.ui.style.ConceptTypography;

public final class GiftShowcaseView extends LinearLayout {
    public interface Listener {
        void onGiftClick(String giftId);
        void onViewAll();
    }

    private final FrameLayout headingButton;
    private final TextView headingView;
    private boolean compact;
    private final ImageView arrowView;
    private final HorizontalScrollView scroller;
    private final LinearLayout track;
    private final TextView emptyView;
    private List<GiftItem> gifts = Collections.emptyList();
    private ShowcaseTheme theme = ShowcaseTheme.dark();
    private ArtworkProvider artworkProvider;
    private Listener listener;
    private String viewAllLabel = "";
    private String authorLabel = "";
    private int scrollOffset;
    private boolean layingOut;

    public GiftShowcaseView(Context context) {
        this(context, null);
    }

    public GiftShowcaseView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GiftShowcaseView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(VERTICAL);
        setPadding(dp(12), dp(4), dp(12), dp(10));
        setClipToOutline(true);

        headingButton = new FrameLayout(context);
        headingButton.setMinimumHeight(dp(48));
        headingButton.setFocusable(true);
        headingButton.setOnClickListener(view -> {
            if (listener != null) {
                listener.onViewAll();
            }
        });
        addView(headingButton, new LayoutParams(LayoutParams.MATCH_PARENT, dp(48)));

        headingView = new TextView(context);
        headingView.setTextSize(16);
        headingView.setTypeface(Typeface.DEFAULT_BOLD);
        headingView.setSingleLine(true);
        headingView.setEllipsize(TextUtils.TruncateAt.END);
        headingView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams headingParams = new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL);
        headingParams.setMarginEnd(dp(40));
        headingButton.addView(headingView, headingParams);

        arrowView = new ImageView(context);
        arrowView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        arrowView.setScaleType(ImageView.ScaleType.CENTER);
        FrameLayout.LayoutParams arrowParams = new FrameLayout.LayoutParams(
                dp(32), dp(32), Gravity.END | Gravity.CENTER_VERTICAL);
        headingButton.addView(arrowView, arrowParams);

        scroller = new HorizontalScrollView(context);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroller.setClipToPadding(false);
        scroller.setOnScrollChangeListener((view, x, y, previousX, previousY) -> {
            if (!layingOut) {
                scrollOffset = x;
            }
        });
        addView(scroller, new LayoutParams(LayoutParams.MATCH_PARENT, dp(72)));

        track = new LinearLayout(context);
        track.setOrientation(HORIZONTAL);
        scroller.addView(track, new HorizontalScrollView.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));

        emptyView = new TextView(context);
        emptyView.setText(R.string.showcase_empty);
        emptyView.setTextSize(13);
        emptyView.setPadding(0, dp(2), 0, dp(6));
        addView(emptyView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        setLabels(context.getText(R.string.showcase_view_all),
                context.getText(R.string.showcase_gift_author), context.getText(R.string.showcase_empty));
        setHeading(context.getText(R.string.showcase_heading));
        applyTheme();
        rebuildTrack();
    }

    public void setGifts(List<GiftItem> items) {
        List<GiftItem> next = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        if (items != null) {
            for (GiftItem gift : items) {
                if (gift == null || !ids.add(gift.getId())) {
                    throw new IllegalArgumentException("Gift IDs must be unique and items non-null");
                }
                next.add(gift);
            }
        }
        gifts = Collections.unmodifiableList(next);
        rebuildTrack();
    }

    public void setHeading(CharSequence heading) {
        headingView.setText(heading == null ? "" : heading);
        updateHeadingDescription();
    }

    public void setLabels(CharSequence viewAllAction, CharSequence giftAuthorLabel, CharSequence emptyState) {
        viewAllLabel = viewAllAction == null ? "" : viewAllAction.toString();
        authorLabel = giftAuthorLabel == null ? "" : giftAuthorLabel.toString();
        emptyView.setText(emptyState == null ? "" : emptyState);
        updateHeadingDescription();
        for (int index = 0; index < track.getChildCount(); index++) {
            track.getChildAt(index).setContentDescription(giftDescription(gifts.get(index)));
        }
    }

    public void setTheme(ShowcaseTheme value) {
        if (value == null) {
            throw new IllegalArgumentException("A showcase theme is required");
        }
        theme = value;
        applyTheme();
        rebuildTrack();
    }

    public void setCompact(boolean value) {
        if (compact == value) {
            return;
        }
        compact = value;
        int headingHeight = dp(compact ? 37 : 48);
        headingButton.setMinimumHeight(headingHeight);
        headingButton.getLayoutParams().height = headingHeight;
        headingView.setTextSize(compact ? 13 : 16);
        headingView.setTypeface(compact
                ? ConceptTypography.weight(ConceptTypography.family(getContext()), 600) : Typeface.DEFAULT_BOLD);
        scroller.getLayoutParams().height = dp(compact ? 53 : 72);
        setPadding(dp(12), dp(4), dp(12), dp(compact ? 7 : 10));
        rebuildTrack();
    }

    public void setArtworkProvider(ArtworkProvider value) {
        artworkProvider = value;
        rebuildTrack();
    }

    public void setListener(Listener value) {
        listener = value;
    }

    public int getScrollOffset() {
        return scrollOffset;
    }

    public void setScrollOffset(int offset) {
        scrollOffset = Math.max(0, offset);
        requestLayout();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        // A wider layout can clamp the visible position temporarily.
        layingOut = true;
        try {
            super.onLayout(changed, left, top, right, bottom);
            scroller.scrollTo(scrollOffset, 0);
        } finally {
            layingOut = false;
        }
    }

    private void applyTheme() {
        GradientDrawable panel = rounded(theme.surfaceColor, 20);
        panel.setStroke(dp(1), theme.outlineColor);
        setBackground(panel);
        headingView.setTextColor(theme.textColor);
        emptyView.setTextColor(theme.secondaryTextColor);
        headingButton.setBackground(ripple(12));
        arrowView.setImageDrawable(new ArrowDrawable(theme.secondaryTextColor, dp(18)));
    }

    private void rebuildTrack() {
        int scrollOffset = getScrollOffset();
        track.removeAllViews();
        boolean empty = gifts.isEmpty();
        scroller.setVisibility(empty ? GONE : VISIBLE);
        emptyView.setVisibility(empty ? VISIBLE : GONE);
        for (int index = 0; index < gifts.size(); index++) {
            GiftItem gift = gifts.get(index);
            ImageView artwork = new GiftArtworkView(getContext());
            artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
            artwork.setPadding(dp(4), dp(4), dp(4), dp(4));
            artwork.setBackground(ripple(16));
            artwork.setFocusable(true);
            artwork.setOnClickListener(view -> {
                if (listener != null) {
                    listener.onGiftClick(gift.getId());
                }
            });
            if (artworkProvider != null) {
                artworkProvider.bind(artwork, gift);
            }
            artwork.setContentDescription(giftDescription(gift));
            int tileSize = dp(compact ? 53 : 72);
            LayoutParams params = new LayoutParams(tileSize, tileSize);
            if (index > 0) {
                params.setMarginStart(dp(8));
            }
            track.addView(artwork, params);
        }
        setScrollOffset(empty ? 0 : scrollOffset);
    }

    private void updateHeadingDescription() {
        String heading = headingView.getText().toString();
        headingButton.setContentDescription(heading.isEmpty() ? viewAllLabel : heading + ". " + viewAllLabel);
    }

    private String giftDescription(GiftItem gift) {
        return gift.getAuthor().isEmpty() ? gift.getTitle()
                : gift.getTitle() + ". " + authorLabel + ": " + gift.getAuthor();
    }

    private RippleDrawable ripple(int radius) {
        return new RippleDrawable(ColorStateList.valueOf(theme.rippleColor),
                null, rounded(0xffffffff, radius));
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class ArrowDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int size;

        ArrowDrawable(int color, int size) {
            this.size = size;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(size / 10f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public void draw(Canvas canvas) {
            float left = getBounds().left;
            float top = getBounds().top;
            float width = getBounds().width();
            float height = getBounds().height();
            path.reset();
            path.moveTo(left + width * .4f, top + height * .25f);
            path.lineTo(left + width * .65f, top + height * .5f);
            path.lineTo(left + width * .4f, top + height * .75f);
            canvas.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return size;
        }

        @Override
        public int getIntrinsicHeight() {
            return size;
        }
    }
}
