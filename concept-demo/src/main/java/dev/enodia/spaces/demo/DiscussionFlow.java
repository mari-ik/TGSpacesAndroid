package dev.enodia.spaces.demo;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

import dev.enodia.spaces.ui.messaging.ChatAppearance;

import static dev.enodia.spaces.demo.ReadingWidgets.BLUE;
import static dev.enodia.spaces.demo.ReadingWidgets.PRIMARY;
import static dev.enodia.spaces.demo.ReadingWidgets.SECONDARY;

final class DiscussionFlow {
    private final Context context;
    private final ReadingSession reading;
    private final ReadingFlow.Host host;
    private final ReadingWidgets widgets;

    DiscussionFlow(Context context, ReadingSession reading, ReadingFlow.Host host, ReadingWidgets widgets) {
        this.context = context;
        this.reading = reading;
        this.host = host;
        this.widgets = widgets;
    }

    View view(FeedData.Post post) {
        return discussionContent(post, false, host::back);
    }

    Dialog preview(FeedData.Post post) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(discussionContent(post, true, dialog::dismiss));
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            window.setWindowAnimations(R.style.LiveDiscussionWindowAnimation);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.53f);
            int height = context.getResources().getDisplayMetrics().heightPixels;
            int width = context.getResources().getDisplayMetrics().widthPixels;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                WindowMetrics metrics = window.getWindowManager().getCurrentWindowMetrics();
                android.graphics.Insets bars = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                height = metrics.getBounds().height() - bars.top - bars.bottom;
                width = metrics.getBounds().width() - bars.left - bars.right;
            }
            window.setLayout(Math.min(width, widgets.livePx(720)), Math.round(height * .54f));
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        return dialog;
    }

    private View discussionContent(FeedData.Post post, boolean compact, Runnable close) {
        LinearLayout layout = widgets.column();
        if (compact) {
            GradientDrawable sheet = new GradientDrawable();
            sheet.setColor(0xff1b1e22);
            float radius = widgets.livePx(28);
            sheet.setCornerRadii(new float[] {radius, radius, radius, radius, 0, 0, 0, 0});
            layout.setBackground(sheet);
        } else {
            layout.setBackground(ChatAppearance.wallpaper(context, ChatAppearance.Palette.SAND));
        }
        layout.setFocusableInTouchMode(true);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        final TextView count;
        if (compact) {
            header.setPadding(widgets.livePx(18), widgets.livePx(14), widgets.livePx(18), widgets.livePx(4));
            int titleSize = Math.max(20, Math.min(24, Math.round(
                    LiveMetrics.reference(context.getResources().getConfiguration().screenWidthDp) * .043f)));
            count = widgets.liveLabel("", titleSize, LiveContent.TEXT, 700);
            count.setMaxLines(1);
            count.setEllipsize(TextUtils.TruncateAt.END);
            updateDiscussionCount(count, post, titleSize);
            header.addView(count, new LinearLayout.LayoutParams(0, -2, 1));

            LinearLayout open = new LinearLayout(context);
            open.setGravity(Gravity.CENTER);
            open.setPadding(widgets.livePx(10), widgets.livePx(7), widgets.livePx(10), widgets.livePx(7));
            open.setBackground(widgets.liveTouch(Color.TRANSPARENT, 20));
            String openLabel = widgets.get(R.string.reading_open_discussion);
            open.setContentDescription(openLabel);
            open.setFocusable(true);
            open.setOnClickListener(view -> {
                close.run();
                host.open("discussion:" + post.id);
            });
            open.addView(widgets.liveLabel(openLabel, 19, LiveContent.ACCENT, 600));
            LinearLayout.LayoutParams jump = new LinearLayout.LayoutParams(widgets.livePx(19), widgets.livePx(19));
            jump.setMarginStart(widgets.livePx(7));
            open.addView(widgets.libraryGlyph(R.drawable.live_diagonal_arrow, LiveContent.ACCENT), jump);
            header.addView(open, new LinearLayout.LayoutParams(-2, widgets.livePx(44)));

            View dismiss = discussionIcon(R.drawable.live_close, LiveContent.TEXT, LiveContent.GLASS,
                    44, 36, 20, widgets.get(R.string.reading_close_comments), close);
            header.addView(dismiss, new LinearLayout.LayoutParams(widgets.livePx(44), widgets.livePx(44)));
        } else {
            header.setPadding(widgets.dp(8), widgets.dp(6), widgets.dp(8), widgets.dp(6));
            count = null;
            Button back = widgets.button("‹", close);
            back.setBackground(ChatAppearance.floating(context));
            back.setContentDescription(widgets.get(R.string.home_back));
            header.addView(back, new LinearLayout.LayoutParams(widgets.dp(44), widgets.dp(44)));
            header.addView(sourceHeader(post), new LinearLayout.LayoutParams(0, -2, 1));
        }
        layout.addView(header, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams source = new LinearLayout.LayoutParams(-1, -2);
        source.setMargins(widgets.livePx(18), widgets.livePx(6), widgets.livePx(18), widgets.livePx(8));
        layout.addView(discussionSource(post, compact ? close : null), source);

        ScrollView scroll = new ScrollView(context);
        LinearLayout messages = widgets.column();
        if (compact) {
            scroll.setFillViewport(true);
            scroll.setVerticalScrollBarEnabled(false);
            messages.setPadding(widgets.livePx(18), widgets.livePx(8), widgets.livePx(18), widgets.livePx(14));
        } else {
            messages.setPadding(widgets.dp(14), widgets.dp(8), widgets.dp(14), widgets.dp(8));
        }
        scroll.addView(messages, new ScrollView.LayoutParams(-1, -2));
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        renderComments(messages, post, compact);
        String routeKey = (compact ? "comment-preview:" : "discussion:") + post.id;
        int offset = reading.offset(routeKey);
        scroll.post(() -> {
            if (!compact && offset == 0) {
                scroll.scrollTo(0, messages.getHeight());
            } else {
                scroll.scrollTo(0, offset);
            }
            scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> reading.offset(routeKey, y));
        });

        if (!host.canParticipate(post)) {
            TextView notice = widgets.liveLabel(widgets.get(R.string.reading_join_to_comment), 15, LiveContent.MUTED, 500);
            notice.setGravity(Gravity.CENTER);
            notice.setPadding(widgets.livePx(16), widgets.livePx(12), widgets.livePx(16), widgets.livePx(15));
            layout.addView(notice, new LinearLayout.LayoutParams(-1, -2));
            return layout;
        }

        LinearLayout composer = new LinearLayout(context);
        composer.setGravity(Gravity.BOTTOM);
        EditText input = widgets.input(R.string.live_comment_hint, 3000);
        GradientDrawable outline = widgets.liveShape(compact ? 0xff22262b : 0xe622262b, 32);
        outline.setStroke(widgets.livePx(1), 0x24e8ecee);
        composer.setBackground(outline);
        composer.setPadding(widgets.livePx(7), widgets.livePx(7), widgets.livePx(7), widgets.livePx(7));
        input.setBackground(null);
        input.setTextSize(LiveMetrics.projected(20));
        input.setTextColor(LiveContent.TEXT);
        input.setHintTextColor(LiveContent.MUTED);
        input.setIncludeFontPadding(false);
        input.setMinHeight(widgets.livePx(48));
        input.setPadding(widgets.livePx(14), widgets.livePx(9), widgets.livePx(14), widgets.livePx(9));
        LiveMetrics.lineHeight(input, 1.35f);
        input.setMinLines(1);
        input.setMaxLines(4);
        input.setText(reading.replyDraft(post.id));
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                reading.replyDraft(post.id, s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        composer.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        Runnable sendReply = () -> {
            if (!host.canParticipate(post)) {
                return;
            }
            String text = input.getText().toString().trim();
            if (!text.isEmpty()) {
                String name = host.commentAuthorName();
                reading.reply(post.id, name.isEmpty() ? widgets.get(R.string.reading_self) : name, text,
                        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(widgets.locale()).format(LocalTime.now()));
                input.setText("");
                renderComments(messages, post, compact);
                if (count != null) {
                    int titleSize = Math.round(LiveMetrics.reference(
                            count.getTextSize() / context.getResources().getDisplayMetrics().scaledDensity));
                    updateDiscussionCount(count, post, titleSize);
                }
                scroll.post(() -> scroll.scrollTo(0, messages.getHeight()));
            }
        };
        View addComment = discussionIcon(R.drawable.live_send, 0xff192025, LiveContent.ACCENT,
                48, 48, 23, widgets.get(R.string.reading_add_reply), sendReply);
        composer.addView(addComment, new LinearLayout.LayoutParams(widgets.livePx(48), widgets.livePx(48)));
        LinearLayout.LayoutParams composerPosition = new LinearLayout.LayoutParams(-1, -2);
        composerPosition.setMargins(widgets.livePx(16), widgets.livePx(8), widgets.livePx(16), widgets.livePx(12));
        layout.addView(composer, composerPosition);
        return layout;
    }

    private View discussionIcon(int drawable, int ink, int fill, int target, int diameter, int glyph,
                                String description, Runnable click) {
        FrameLayout button = new FrameLayout(context);
        button.setContentDescription(description);
        button.setFocusable(true);
        button.setOnClickListener(view -> click.run());
        ImageView icon = widgets.libraryGlyph(drawable, ink);
        int padding = Math.round((widgets.livePx(diameter) - widgets.livePx(glyph)) / 2f);
        icon.setPadding(padding, padding, padding, padding);
        icon.setBackground(widgets.liveTouch(fill, diameter / 2));
        button.addView(icon, new FrameLayout.LayoutParams(widgets.livePx(diameter), widgets.livePx(diameter), Gravity.CENTER));
        button.setMinimumWidth(widgets.livePx(target));
        button.setMinimumHeight(widgets.livePx(target));
        return button;
    }

    private void updateDiscussionCount(TextView view, FeedData.Post post, int titleSize) {
        String title = widgets.get(R.string.reading_comments);
        String counter = " " + widgets.number(reading.commentCount(post));
        SpannableString label = new SpannableString(title + counter);
        label.setSpan(new ForegroundColorSpan(LiveContent.MUTED),
                title.length(), label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new RelativeSizeSpan(19f / titleSize),
                title.length(), label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(label);
        view.setContentDescription(widgets.get(R.string.reading_comment_count, widgets.number(reading.commentCount(post))));
    }

    private View sourceHeader(FeedData.Post post) {
        LinearLayout card = new LinearLayout(context);
        card.setGravity(Gravity.CENTER_VERTICAL);
        String sourceName = post.sourceName.isEmpty() ? widgets.get(R.string.reading_comments) : post.sourceName;
        if (!post.sourceId.isEmpty()) {
            card.addView(widgets.sourceAvatar(post.sourceKind, post.sourceId, sourceName, 40),
                    new LinearLayout.LayoutParams(widgets.dp(40), widgets.dp(40)));
            card.setFocusable(true);
            card.setOnClickListener(view -> host.openPublicationSource(post));
        }
        LinearLayout copy = widgets.column();
        copy.setPadding(widgets.dp(8), 0, widgets.dp(4), 0);
        copy.addView(widgets.text(sourceName, 16, PRIMARY, true));
        copy.addView(widgets.text(widgets.get(R.string.reading_comments_subtitle), 13, SECONDARY, false));
        card.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        return card;
    }

    private View discussionSource(FeedData.Post post, Runnable dismissPreview) {
        LinearLayout preview = new LinearLayout(context);
        preview.setGravity(Gravity.CENTER_VERTICAL);
        preview.setPadding(0, widgets.livePx(8), 0, widgets.livePx(8));
        preview.setBackground(widgets.liveTouch(Color.TRANSPARENT, 12));
        int thumbnail = widgets.livePx(54);
        String imageKey = post.cover.isEmpty() && !post.photos.isEmpty() ? post.photos.get(0) : post.cover;
        Drawable cover = widgets.drawable(imageKey);
        View image = null;
        if (cover != null) {
            ImageView artwork = new ImageView(context);
            artwork.setImageDrawable(cover);
            artwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
            artwork.setBackground(widgets.liveShape(0xff25292d, 12));
            artwork.setClipToOutline(true);
            image = artwork;
        } else if (!post.sourceId.isEmpty()) {
            image = widgets.sourceAvatar(post.sourceKind, post.sourceId, post.sourceName,
                    Math.round(LiveMetrics.projected(54)));
        }
        if (image != null) {
            LinearLayout.LayoutParams thumbnailPosition = new LinearLayout.LayoutParams(thumbnail, thumbnail);
            thumbnailPosition.setMarginEnd(widgets.livePx(12));
            preview.addView(image, thumbnailPosition);
        }
        LinearLayout copy = widgets.column();
        copy.setPaddingRelative(0, 0, widgets.livePx(12), 0);
        if (!post.sourceName.isEmpty()) {
            TextView author = widgets.liveLabel(post.sourceName, 14, LiveContent.MUTED, 400);
            author.setMaxLines(1);
            author.setEllipsize(TextUtils.TruncateAt.END);
            copy.addView(author);
        }
        TextView title = widgets.liveLabel(post.title, 18, LiveContent.TEXT, 600);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LiveMetrics.lineHeight(title, 1.35f);
        LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(-1, -2);
        titlePosition.topMargin = widgets.livePx(3);
        copy.addView(title, titlePosition);
        preview.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        preview.addView(widgets.libraryGlyph(R.drawable.live_chevron, LiveContent.MUTED),
                new LinearLayout.LayoutParams(widgets.livePx(20), widgets.livePx(20)));
        preview.setContentDescription(widgets.get(R.string.reading_open_publication, post.title));
        preview.setFocusable(true);
        preview.setOnClickListener(view -> {
            if (dismissPreview != null) {
                dismissPreview.run();
            }
            host.openPublicationSource(post);
        });
        return preview;
    }

    private void renderComments(LinearLayout target, FeedData.Post post, boolean compact) {
        target.removeAllViews();
        target.setGravity(Gravity.TOP | Gravity.START);
        for (FeedData.Comment comment : post.comments) {
            addDiscussionReply(target, comment, compact);
        }
        for (FeedData.Comment comment : reading.replies(post.id)) {
            addDiscussionReply(target, comment, compact);
        }
        if (target.getChildCount() == 0) {
            if (compact) {
                target.setGravity(Gravity.CENTER);
                TextView empty = widgets.liveLabel(widgets.get(R.string.reading_no_comments), 18, LiveContent.MUTED, 400);
                empty.setPadding(widgets.livePx(14), widgets.livePx(8), widgets.livePx(14), widgets.livePx(8));
                empty.setBackground(widgets.liveShape(LiveContent.GLASS, 20));
                target.addView(empty, new LinearLayout.LayoutParams(-2, -2));
            } else {
                target.addView(widgets.text(widgets.get(R.string.reading_no_comments), 15, SECONDARY, false));
            }
        }
    }

    private void addDiscussionReply(LinearLayout target, FeedData.Comment comment, boolean compact) {
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        if (compact && target.getChildCount() > 0) {
            position.topMargin = widgets.livePx(18);
        }
        target.addView(commentRow(comment, compact), position);
    }

    private View commentRow(FeedData.Comment comment, boolean compact) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity((comment.own && !compact ? Gravity.END : Gravity.START) | Gravity.TOP);
        if (!compact) {
            row.setPadding(0, widgets.dp(4), 0, widgets.dp(4));
        }
        String name = comment.name.isEmpty() ? widgets.get(R.string.reading_participant) : comment.name;
        if (compact || !comment.own) {
            int avatarSize = compact ? Math.round(LiveMetrics.projected(42)) : 32;
            View avatar = widgets.sourceAvatar("profile", comment.authorId, name, avatarSize);
            LinearLayout.LayoutParams mark = new LinearLayout.LayoutParams(widgets.dp(avatarSize), widgets.dp(avatarSize));
            mark.setMarginEnd(compact ? widgets.livePx(12) : widgets.dp(8));
            row.addView(avatar, mark);
            if (!comment.authorId.isEmpty() && !comment.own
                    && host.publicationIdentity("profile", comment.authorId) != null) {
                avatar.setFocusable(true);
                avatar.setOnClickListener(view -> host.open("profile:" + comment.authorId));
            }
        }
        if (compact) {
            LinearLayout copy = widgets.column();
            LinearLayout metadata = new LinearLayout(context);
            metadata.setGravity(Gravity.BOTTOM);
            TextView author = widgets.liveLabel(name, 18, LiveContent.TEXT, 700);
            author.setMaxLines(1);
            author.setEllipsize(TextUtils.TruncateAt.END);
            metadata.addView(author, new LinearLayout.LayoutParams(-2, -2, 1));
            if (!comment.time.isEmpty()) {
                LinearLayout.LayoutParams timePosition = new LinearLayout.LayoutParams(-2, -2);
                timePosition.setMarginStart(widgets.livePx(9));
                metadata.addView(widgets.liveLabel(comment.time, 14, LiveContent.MUTED, 400), timePosition);
            }
            copy.addView(metadata, new LinearLayout.LayoutParams(-2, -2));
            TextView body = widgets.liveLabel(comment.text, 20, LiveContent.TEXT, 400);
            LiveMetrics.lineHeight(body, 1.4f);
            LinearLayout.LayoutParams copyPosition = new LinearLayout.LayoutParams(-1, -2);
            copyPosition.topMargin = widgets.livePx(3);
            copy.addView(body, copyPosition);
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            return row;
        }
        LinearLayout bubble = widgets.column();
        bubble.setPadding(widgets.dp(12), widgets.dp(9), widgets.dp(12), widgets.dp(9));
        bubble.setBackground(ChatAppearance.bubble(context, ChatAppearance.Palette.SAND, comment.own));
        if (!comment.own) {
            bubble.addView(widgets.text(name, 14, BLUE, true));
        }
        TextView body = widgets.text(comment.text, 15, PRIMARY, false);
        body.setMaxWidth(context.getResources().getDisplayMetrics().widthPixels - widgets.dp(126));
        bubble.addView(body);
        if (!comment.time.isEmpty() || comment.own) {
            TextView time = widgets.text(comment.time + (comment.own ? "  ✓✓" : ""), 12, SECONDARY, false);
            time.setGravity(Gravity.END);
            bubble.addView(time);
        }
        row.addView(bubble, new LinearLayout.LayoutParams(-2, -2));
        return row;
    }

}
