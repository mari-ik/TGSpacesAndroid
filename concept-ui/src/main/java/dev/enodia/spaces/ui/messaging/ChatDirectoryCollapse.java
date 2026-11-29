package dev.enodia.spaces.ui.messaging;

import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ScrollView;

/** Animates the directory header using the position of its scrolling content. */
final class ChatDirectoryCollapse {
    private final FrameLayout root;
    private final FrameLayout avatars;
    private final ScrollView list;
    private final EditText search;
    private final MessagingViews.StoryStrip stories;
    private final View storyButton;
    private final Rect[] expandedMarks;
    private final Rect compactStack = new Rect();
    private final Rect brandClip = new Rect();
    private final int avatarSize;
    private final int avatarStep;
    private final int stackWidth;
    private final int searchWidth;
    private View logo;
    private View brand;
    private View name;
    private View subtitle;
    private View segment;
    private View searchButton;
    private View searchToolbar;
    private float storyRange = 1f;
    private float searchStart;
    private float searchRange = 1f;
    private float lastStory = -1f;
    private float lastSearch = -1f;
    private int pendingScroll = -1;
    private boolean laidOut;

    ChatDirectoryCollapse(Context context, FrameLayout root, ScrollView list, EditText search,
                          MessagingViews.StoryStrip stories, String expandStories) {
        this.root = root;
        this.list = list;
        this.search = search;
        this.stories = stories;
        avatarSize = dp(28);
        avatarStep = dp(10);
        stackWidth = dp(30) + Math.max(0, stories.smallMarks.size() - 1) * avatarStep;
        searchWidth = dp(36);
        storyButton = new View(context);
        storyButton.setContentDescription(expandStories);
        storyButton.setOnClickListener(view -> list.smoothScrollTo(0, 0));
        setAvailable(storyButton, false);
        avatars = new FrameLayout(context);
        avatars.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        avatars.setVisibility(View.INVISIBLE);
        expandedMarks = new Rect[stories.smallMarks.size()];
        for (int index = expandedMarks.length - 1; index >= 0; index--) {
            expandedMarks[index] = new Rect();
            View avatar = stories.smallMarks.get(index);
            avatar.setPivotX(0f);
            avatar.setPivotY(0f);
            avatars.addView(avatar, new FrameLayout.LayoutParams(avatarSize, avatarSize, Gravity.TOP | Gravity.LEFT));
        }
    }

    View bindBar(View bar, View logo, View brand, View name, View subtitle, View segment,
                 View compactSearch, boolean hasMenu) {
        this.logo = logo;
        this.brand = brand;
        this.name = name;
        this.subtitle = subtitle;
        this.segment = segment;
        searchButton = compactSearch;
        searchButton.setOnClickListener(view -> {
            list.scrollTo(0, 0);
            search.requestFocus();
            search.post(() -> {
                InputMethodManager keyboard = search.getContext().getSystemService(InputMethodManager.class);
                if (keyboard != null && search.hasFocus() && search.isAttachedToWindow()) {
                    keyboard.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
                }
            });
        });
        searchButton.setVisibility(View.INVISIBLE);
        setAvailable(searchButton, false);

        // Keep the bar measured in its expanded state. Only the contents move as it folds.
        FrameLayout header = new FrameLayout(bar.getContext());
        header.addView(bar, new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams stack = new FrameLayout.LayoutParams(stackWidth, dp(32),
                Gravity.START | Gravity.CENTER_VERTICAL);
        stack.setMarginStart(bar.getPaddingStart());
        header.addView(storyButton, stack);
        FrameLayout.LayoutParams find = new FrameLayout.LayoutParams(searchWidth, dp(44),
                Gravity.END | Gravity.CENTER_VERTICAL);
        find.setMarginEnd(bar.getPaddingEnd() + (hasMenu ? dp(36) : 0));
        header.addView(searchButton, find);
        return header;
    }

    void attach(View expandedSearch, int offset) {
        searchToolbar = expandedSearch;
        pendingScroll = Math.max(0, offset);
        root.addView(avatars, new FrameLayout.LayoutParams(-1, -1));
        View.OnLayoutChangeListener geometryChanged =
                (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> measure();
        root.addOnLayoutChangeListener(geometryChanged);
        list.addOnLayoutChangeListener(geometryChanged);
        list.getChildAt(0).addOnLayoutChangeListener(geometryChanged);
        searchToolbar.addOnLayoutChangeListener(geometryChanged);
        stories.expanded.setOnScrollChangeListener((view, x, y, oldX, oldY) -> measure());
    }

    private void measure() {
        if (stories.expanded.getHeight() == 0 || searchToolbar.getHeight() == 0 || list.getHeight() == 0) {
            return;
        }
        float overlap = dp(18);
        storyRange = Math.max(1f, Math.min(dp(96), stories.expanded.getHeight() * .8f));
        searchStart = searchToolbar.getTop() - overlap;
        searchRange = Math.max(1f, searchToolbar.getHeight() + overlap);
        int minimum = reserveCollapseTravel();
        position(storyButton, compactStack);
        for (int index = 0; index < expandedMarks.length; index++) {
            Rect mark = expandedMarks[index];
            position(stories.largeMarks.get(index), mark);
            // Keep an unscrolled origin so vertical travel is applied exactly once.
            mark.offset(0, list.getScrollY());
        }
        lastStory = -1f;
        lastSearch = -1f;
        laidOut = true;
        if (pendingScroll >= 0 && list.getChildAt(0).getHeight() >= minimum) {
            int offset = pendingScroll;
            pendingScroll = -1;
            list.scrollTo(0, offset);
        }
        update();
    }

    private int reserveCollapseTravel() {
        View content = list.getChildAt(0);
        int viewport = list.getHeight() - list.getPaddingTop() - list.getPaddingBottom();
        int travel = (int) Math.ceil(Math.max(storyRange, searchStart + searchRange));
        int minimum = viewport + travel;
        if (content.getMinimumHeight() != minimum) {
            content.setMinimumHeight(minimum);
            content.post(content::requestLayout);
        }
        return minimum;
    }

    void update() {
        if (!laidOut) {
            return;
        }
        int travel = list.getScrollY();
        float storyProgress = clamp(travel / storyRange);
        float searchProgress = clamp((travel - searchStart) / searchRange);
        if (storyProgress == lastStory && searchProgress == lastSearch) {
            return;
        }
        boolean rtl = storyButton.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int direction = rtl ? -1 : 1;
        float storyOffset = direction * stackWidth * settleHorizontally(storyProgress);
        float searchOffset = direction * searchWidth * searchProgress;
        logo.setTranslationX(storyOffset);
        brand.setTranslationX(storyOffset);
        if (segment != null) {
            segment.setTranslationX(-searchOffset);
        }
        clipBrand(storyOffset, searchOffset, rtl);
        name.setTranslationY((brand.getHeight() - name.getHeight()) * .5f * storyProgress);
        subtitle.setAlpha(1f - storyProgress);

        if (searchProgress != lastSearch) {
            searchButton.setVisibility(searchProgress > 0f ? View.VISIBLE : View.INVISIBLE);
            searchButton.setAlpha(searchProgress);
            setAvailable(searchButton, searchProgress >= .6f);
            fadeExpanded(searchToolbar, searchProgress);
        }
        if (storyProgress != lastStory) {
            setAvailable(storyButton, storyProgress >= .8f);
            stories.expanded.setVisibility(storyProgress == 1f ? View.INVISIBLE : View.VISIBLE);
            for (View detail : stories.details) {
                detail.setAlpha(1f - storyProgress);
            }
            positionAvatars(storyProgress, rtl);
        }
        lastStory = storyProgress;
        lastSearch = searchProgress;
    }

    private void clipBrand(float storyOffset, float searchOffset, boolean rtl) {
        int width = brand.getWidth();
        int overlap = Math.min(width, Math.round(Math.abs(storyOffset + searchOffset)));
        if (overlap == 0) {
            brand.setClipBounds(null);
            return;
        }
        brandClip.set(rtl ? overlap : 0, 0, rtl ? width : width - overlap, brand.getHeight());
        brand.setClipBounds(brandClip);
    }

    private void positionAvatars(float progress, boolean rtl) {
        // Narrow the overlap between the scrollable marks and the overlay to a few pixels.
        float overlayAlpha = clamp(progress * 32f);
        // Make room beside the title before the compact stack rises into the bar.
        float horizontal = settleHorizontally(progress);
        float vertical = progress * progress;
        avatars.setVisibility(progress > 0f ? View.VISIBLE : View.INVISIBLE);
        for (int index = 0; index < expandedMarks.length; index++) {
            stories.largeMarks.get(index).setAlpha(1f - overlayAlpha);
            Rect start = expandedMarks[index];
            View avatar = stories.smallMarks.get(index);
            float inset = index * avatarStep;
            float targetX = rtl ? compactStack.right - avatarSize - inset : compactStack.left + inset;
            float targetY = compactStack.exactCenterY() - avatarSize * .5f;
            float ratio = start.width() / (float) avatarSize;
            float scale = lerp(ratio, 1f, horizontal);
            avatar.setScaleX(scale);
            avatar.setScaleY(scale);
            avatar.setTranslationX(lerp(start.left, targetX, horizontal));
            avatar.setTranslationY(lerp(start.top, targetY, vertical));
            avatar.setAlpha(overlayAlpha);
        }
    }

    private void position(View view, Rect rect) {
        rect.set(0, 0, view.getWidth(), view.getHeight());
        root.offsetDescendantRectToMyCoords(view, rect);
    }

    private static void fadeExpanded(View view, float progress) {
        view.setAlpha(1f - progress);
        view.setVisibility(progress == 1f ? View.INVISIBLE : View.VISIBLE);
    }

    private static void setAvailable(View view, boolean available) {
        view.setClickable(available);
        view.setFocusable(available);
        view.setImportantForAccessibility(available
                ? View.IMPORTANT_FOR_ACCESSIBILITY_YES : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private int dp(float value) {
        return Math.round(value * root.getResources().getDisplayMetrics().density);
    }

    private static float settleHorizontally(float progress) {
        return progress * (2f - progress);
    }

    private static float lerp(float from, float to, float progress) {
        return from + (to - from) * progress;
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
