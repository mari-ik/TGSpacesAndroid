package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.ScrollView;

import java.util.function.IntConsumer;

/** Displays one publication while its long caption can scroll independently. */
final class LiveViewport extends FrameLayout {
    private static final int NO_GESTURE = 0;
    private static final int SLIDE = 1;
    private static final int PUBLICATION = 2;
    private static final int CHILD_SCROLL = 3;

    private final int touchSlop;
    private final float pageThreshold;
    private final boolean canPreviousPost;
    private final boolean canNextPost;
    private final boolean canPreviousSlide;
    private final boolean canNextSlide;
    private final IntConsumer changePost;
    private final IntConsumer changeSlide;
    private final Rect touchArea = new Rect();
    private ScrollView caption;
    private View captionContent;
    private View slidePicker;
    private float startX;
    private float startY;
    private boolean onCaption;
    private boolean onPicker;
    private boolean multiplePointers;
    private boolean moved;
    private int gesture;

    LiveViewport(Context context, int post, int postCount, int slide, int slideCount,
                 IntConsumer changePost, IntConsumer changeSlide) {
        super(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        pageThreshold = Math.max(touchSlop * 2, LiveMetrics.pixels(context, 36));
        canPreviousPost = changePost != null && post > 0;
        canNextPost = changePost != null && post + 1 < postCount;
        canPreviousSlide = slide > 0;
        canNextSlide = slide + 1 < slideCount;
        this.changePost = changePost;
        this.changeSlide = changeSlide;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setScrollTargets(ScrollView caption, View captionContent, View slidePicker) {
        this.caption = caption;
        this.captionContent = captionContent;
        this.slidePicker = slidePicker;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                start(event);
                return super.dispatchTouchEvent(event);
            case MotionEvent.ACTION_POINTER_DOWN:
                multiplePointers = true;
                return ownsDrag() || super.dispatchTouchEvent(event);
            case MotionEvent.ACTION_MOVE:
                classify(event);
                return ownsDrag() || super.dispatchTouchEvent(event);
            case MotionEvent.ACTION_UP:
                classify(event);
                if (ownsDrag()) {
                    float distance = gesture == SLIDE ? event.getX() - startX : event.getY() - startY;
                    if (!multiplePointers && Math.abs(distance) >= pageThreshold) {
                        navigate(gesture, distance < 0 ? 1 : -1);
                    }
                    return true;
                }
                if (gesture != CHILD_SCROLL && (moved || multiplePointers)) {
                    cancelChild(event);
                    return true;
                }
                return super.dispatchTouchEvent(event);
            default:
                return super.dispatchTouchEvent(event);
        }
    }

    /** Lets the platform fling between cards and reserves horizontal gestures for each card. */
    static final class FeedList extends ListView {
        private final int touchSlop;
        private float startX;
        private float startY;
        private boolean horizontal;

        FeedList(Context context) {
            super(context);
            touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            setItemsCanFocus(true);
            setSelector(android.R.color.transparent);
            setDivider(null);
            setDividerHeight(0);
            setOverScrollMode(OVER_SCROLL_NEVER);
            setVerticalScrollBarEnabled(false);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                startX = event.getX();
                startY = event.getY();
                horizontal = false;
            } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dx = Math.abs(event.getX() - startX);
                float dy = Math.abs(event.getY() - startY);
                horizontal |= dx > touchSlop && dx > dy * 1.4f;
                if (horizontal || dx > dy) {
                    return false;
                }
            }
            return super.onInterceptTouchEvent(event);
        }

        @Override
        public void requestDisallowInterceptTouchEvent(boolean disallow) {
            if (!disallow || horizontal) {
                super.requestDisallowInterceptTouchEvent(disallow);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // The background participates in drags even when the focused card has no click action.
        super.onTouchEvent(event);
        return true;
    }

    private boolean ownsDrag() {
        return gesture == SLIDE || gesture == PUBLICATION;
    }

    private void start(MotionEvent event) {
        gesture = NO_GESTURE;
        moved = false;
        multiplePointers = false;
        startX = event.getX();
        startY = event.getY();
        int rawX = Math.round(event.getRawX());
        int rawY = Math.round(event.getRawY());
        onCaption = contains(caption, rawX, rawY) && contains(captionContent, rawX, rawY);
        onPicker = contains(slidePicker, rawX, rawY);
    }

    private boolean contains(View view, int x, int y) {
        return view != null && view.getGlobalVisibleRect(touchArea) && touchArea.contains(x, y);
    }

    private void classify(MotionEvent event) {
        if (gesture != NO_GESTURE || multiplePointers || event.getPointerCount() != 1) {
            return;
        }
        float dx = event.getX() - startX;
        float dy = event.getY() - startY;
        float horizontal = Math.abs(dx);
        float vertical = Math.abs(dy);
        moved |= Math.max(horizontal, vertical) > touchSlop;
        if (horizontal > touchSlop && horizontal > vertical * 1.4f) {
            int direction = dx < 0 ? 1 : -1;
            gesture = onPicker && slidePicker.canScrollHorizontally(direction) ? CHILD_SCROLL : SLIDE;
        } else if (vertical > touchSlop && vertical > horizontal * 1.2f) {
            int direction = dy < 0 ? 1 : -1;
            gesture = changePost == null || onCaption && caption.canScrollVertically(direction)
                    ? CHILD_SCROLL : PUBLICATION;
        }
        if (ownsDrag()) {
            cancelChild(event);
        }
    }

    private void cancelChild(MotionEvent source) {
        // A nested ScrollView may disallow interception. Cancel before sending the completed swipe,
        // so neither its target nor a rail button receives a release as a click.
        MotionEvent cancel = MotionEvent.obtain(source);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
    }

    private boolean navigate(int axis, int direction) {
        if (axis == SLIDE && (direction < 0 ? canPreviousSlide : canNextSlide)) {
            changeSlide.accept(direction);
            return true;
        }
        if (axis == PUBLICATION && (direction < 0 ? canPreviousPost : canNextPost)) {
            changePost.accept(direction);
            return true;
        }
        return false;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(ScrollView.class.getName());
        info.setScrollable(canPreviousPost || canNextPost || canPreviousSlide || canNextSlide);
        if (canPreviousPost) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        }
        if (canNextPost) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        }
        if (canPreviousSlide) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT);
        }
        if (canNextSlide) {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT);
        }
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) {
            return navigate(PUBLICATION, 1);
        }
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            return navigate(PUBLICATION, -1);
        }
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_RIGHT.getId()) {
            return navigate(SLIDE, 1);
        }
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_LEFT.getId()) {
            return navigate(SLIDE, -1);
        }
        return super.performAccessibilityAction(action, arguments);
    }
}
