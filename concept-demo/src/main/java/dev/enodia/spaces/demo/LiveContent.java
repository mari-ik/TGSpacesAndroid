package dev.enodia.spaces.demo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ScaleDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

final class LiveContent {
    static final int INK = 0xfff1f3f2;
    static final int ACCENT = 0xffa9d8e4;
    static final int GLASS = 0x85191c1f;
    static final int TEXT = 0xffe8ecee;
    static final int MUTED = 0xffa4acb1;
    private static final int PROSE = 0xffd0d6d8;
    private static final int PERSPECTIVE = 0xff77b4ff;
    private static final int EVENT = 0xffe7be8d;

    private final Context context;
    private final FeedData.Post post;
    private final FeedData.Slide slide;
    private final int page;
    private final ReadingSession reading;
    private final IntConsumer openSlide;
    private final Runnable refresh;
    private final Runnable openFull;
    private final Runnable enterFocus;
    private final Typeface font;
    private final Locale locale;
    private final LinearLayout content;
    private final float cardHeight;
    private final boolean preview;
    private final BooleanSupplier canParticipate;

    LiveContent(Context context, FeedData.Post post, int page, ReadingSession reading,
                IntConsumer openSlide, Runnable refresh, Runnable openFull, Runnable enterFocus,
                float cardHeight, boolean preview, BooleanSupplier canParticipate) {
        this.context = context;
        this.post = post;
        this.page = page;
        this.slide = post.slides.get(page);
        this.reading = reading;
        this.openSlide = openSlide;
        this.refresh = refresh;
        this.openFull = openFull;
        this.enterFocus = enterFocus;
        this.cardHeight = cardHeight;
        this.preview = preview;
        this.canParticipate = canParticipate;
        this.font = context.getResources().getFont(R.font.manrope);
        this.locale = context.getResources().getConfiguration().getLocales().get(0);
        this.content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
    }

    View create() {
        if (isThought(post)) {
            thought();
            return content;
        }
        switch (post.format) {
            case "update":
                update();
                break;
            case "collection":
                collection();
                break;
            case "perspectives":
                perspectives();
                break;
            case "event":
                event();
                break;
            default:
                article();
        }
        return content;
    }

    static boolean isThought(FeedData.Post post) {
        return "thought".equals(post.format) || "quote".equals(post.presentation);
    }

    private void article() {
        boolean checklist = "checklist".equals(post.format);
        boolean guide = "guide".equals(post.format);
        boolean serial = "serial".equals(post.format);
        boolean poll = "poll".equals(post.format);
        boolean record = "record".equals(post.format);
        int bodySize = guide || serial ? 22 : checklist || "longread".equals(post.format) && page > 0 ? 20 : 14;
        String category = context.getString(formatLabel(post.format));
        LinearLayout format = pill(category, formatIcon(post.format), 0xffe1e8eb, GLASS, 10, 20);
        if (!post.duration.isEmpty()) {
            TextView duration = label("· " + post.duration, 10, 0xffe1e8eb, 500, 1.3f);
            duration.setAlpha(.7f);
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
            position.setMarginStart(dp(6));
            format.addView(duration, position);
        }
        if (record && enterFocus != null) {
            interactive(format, category, enterFocus);
        }
        add(content, format, 0, -2);
        if (serial) {
            copy(content, post.title, 16, 0xffbbcedc, 400, 1.4f, 12);
        }
        heading(content, guide && page > 0 ? page + ". " + title() : title(), checklist ? 35 : titleSize(), 10);
        if (serial) {
            String chapter = context.getString(R.string.live_chapter_count, page + 1, post.slides.size());
            if (!slide.readingTime.isEmpty()) {
                chapter += " · " + slide.readingTime;
            }
            copy(content, chapter, 16, 0xffbbcedc, 400, 1.4f, 9);
        }
        copy(content, slide.subtitle, bodySize, PROSE, 400, 1.6f, 12);
        copy(content, slide.body, bodySize, PROSE, 400, 1.6f, 12);
        if (!slide.quote.isEmpty()) {
            quotation();
        }
        for (FeedData.Section section : slide.sections) {
            copy(content, section.title, bodySize, TEXT, 650, 1.4f, 12);
            copy(content, section.text, bodySize, PROSE, 400, 1.6f, 4);
        }
        if (slide.sections.isEmpty()) {
            list(slide.items, post.listStyle, bodySize, ACCENT);
        }
        for (FeedData.Point point : slide.points) {
            structuredPoint(point, bodySize);
        }
        if (poll || !slide.choices.isEmpty()) {
            poll();
        }
        if (guide && page == 0) {
            guide();
        }
        if (serial) {
            LinearLayout read = pill(context.getString(R.string.live_read_full), R.drawable.space_ui_note,
                    0xffd1ebf8, 0x1caacbdd, 18, 28);
            read.setPadding(dp(13), dp(9), dp(13), dp(9));
            GradientDrawable surface = shape(0x1caacbdd, 28);
            surface.setStroke(Math.max(1, dp(.5f)), 0x30aacbdd);
            read.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28a9d8e4), surface, null));
            interactive(read, context.getString(R.string.live_read_full), openFull);
            add(content, read, 20, -2);
        }
    }

    private void update() {
        String label = page == 0 ? context.getString(R.string.live_telegram_update) : slide.label;
        int icon = page == 0 ? dev.enodia.spaces.ui.R.drawable.dashboard_icon_send : formatIcon(slide.format);
        add(content, pill(label, icon, 0xff9bd9ff, Color.TRANSPARENT, 11, 0), 0, -2);
        TextView title = heading(content, title(), Math.max(23, Math.min(35, heightPercentage(.045f))), 9);
        if (page == 0) {
            String opening = context.getString(R.string.live_update_title_intro);
            String ending = context.getString(R.string.live_update_title_end);
            android.text.SpannableString split = new android.text.SpannableString(opening + "\n" + ending);
            split.setSpan(new android.text.style.ForegroundColorSpan(0xff9edcff), 0, opening.length(), 0);
            title.setText(split);
            title.setContentDescription(slide.title);
            // Keep the actual text available as one accessibility label while showing its headline break.
            title.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setText(slide.title);
                }
            });
        }
        int bodySize = Math.max(11, Math.min(14, heightPercentage(.0205f)));
        copy(content, slide.body, bodySize, 0xffe4eef6, 500, 1.55f, 11);
        copy(content, page == 0 ? context.getString(R.string.live_update_hint) : slide.usage,
                12, 0xffacc9dd, 500, 1.5f, 10);
    }

    private void structuredPoint(FeedData.Point point, int size) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(9), dp(7), dp(9), dp(7));
        row.setBackground(shape(0x70363c41, 12));
        int iconResource;
        switch (point.icon) {
            case "info": iconResource = R.drawable.space_ui_info; break;
            case "layers": iconResource = R.drawable.space_ui_layers; break;
            case "compass": iconResource = R.drawable.reading_saved_compass; break;
            default: iconResource = R.drawable.space_ui_note;
        }
        ImageView mark = icon(iconResource, ACCENT);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(dp(17), dp(17));
        markSize.setMarginEnd(dp(8));
        row.addView(mark, markSize);

        TextView copy = label("", size, PROSE, 500, 1.45f);
        String prefix = point.label.isEmpty() ? "" : point.label + ": ";
        SpannableString text = new SpannableString(prefix + point.text);
        if (!prefix.isEmpty()) {
            text.setSpan(new StyleSpan(Typeface.BOLD), 0, point.label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        copy.setText(text);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        add(content, row, 6, -1);
    }

    private void quotation() {
        LinearLayout row = new LinearLayout(context);
        View rule = new View(context);
        rule.setBackgroundColor(ACCENT);
        row.addView(rule, new LinearLayout.LayoutParams(dp(2), -1));
        TextView quote = label(slide.quote, 16, 0xffdce8eb, 500, 1.5f);
        quote.setTypeface(context.getResources().getFont(R.font.lora), Typeface.ITALIC);
        quote.setFontVariationSettings("'wght' 500");
        LiveMetrics.lineHeight(quote, 1.5f);
        LinearLayout.LayoutParams textPosition = new LinearLayout.LayoutParams(0, -2, 1);
        textPosition.setMarginStart(dp(12));
        row.addView(quote, textPosition);
        add(content, row, 16, -1);
    }

    private void list(List<String> items, String style, int size, int accent) {
        for (int index = 0; index < items.size(); index++) {
            LinearLayout row = new LinearLayout(context);
            View marker;
            if ("checks".equals(style) || style.isEmpty()) {
                marker = icon(R.drawable.space_ui_check, accent);
            } else {
                String alphabet = context.getString(R.string.compose_alphabet);
                String value = "•";
                if ("numbers".equals(style)) {
                    value = (index + 1) + ".";
                } else if ("letters".equals(style) && index < alphabet.length()) {
                    value = alphabet.charAt(index) + ".";
                }
                marker = label(value, size, accent, 650, 1.4f);
            }
            marker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(dp(21), dp(size + 2));
            markSize.setMarginEnd(dp(9));
            row.addView(marker, markSize);
            row.addView(label(items.get(index), size, 0xffe0e7e9, 550, 1.4f), new LinearLayout.LayoutParams(0, -2, 1));
            add(content, row, index == 0 ? 16 : 9, -1);
        }
    }

    private void poll() {
        if (slide.choices.isEmpty()) {
            return;
        }
        int selected = reading.vote(post.id);
        int total = selected >= 0 ? 1 : 0;
        for (FeedData.Choice choice : slide.choices) {
            total += choice.votes;
        }
        for (int index = 0; index < slide.choices.size(); index++) {
            FeedData.Choice choice = slide.choices.get(index);
            int target = index;
            boolean chosen = selected == index;
            int votes = choice.votes + (chosen ? 1 : 0);
            int percent = Math.round(100f * votes / Math.max(1, total));
            FrameLayout row = new FrameLayout(context);
            ScaleDrawable fill = new ScaleDrawable(shape(chosen ? 0x6071b2c2 : 0x24a9d8e4, 11),
                    Gravity.START, 1f, 0f);
            LayerDrawable track = new LayerDrawable(new Drawable[] {shape(0xbc171b1f, 18), fill});
            track.setLevel(percent * 100);
            row.setBackground(track);
            LinearLayout values = new LinearLayout(context);
            values.setGravity(Gravity.CENTER_VERTICAL);
            values.setMinimumHeight(dp(44));
            values.setPadding(dp(11), dp(9), dp(11), dp(9));
            values.addView(label(choice.label, 12, 0xffe6ecee, 550, 1.4f), new LinearLayout.LayoutParams(0, -2, 1));
            TextView result = label(percent + "%", 11, 0xffc7d2d6, 500, 1.4f);
            LinearLayout.LayoutParams resultSize = new LinearLayout.LayoutParams(-2, -2);
            resultSize.setMarginStart(dp(8));
            values.addView(result, resultSize);
            if (chosen) {
                LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(dp(12), dp(12));
                markSize.setMarginStart(dp(4));
                values.addView(icon(R.drawable.space_ui_check, ACCENT), markSize);
            }
            values.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            row.addView(values, new FrameLayout.LayoutParams(-1, -2));
            row.setSelected(chosen);
            if (Build.VERSION.SDK_INT >= 30) {
                row.setStateDescription(context.getString(R.string.reading_vote_result, percent, votes));
            }
            row.setForeground(new RippleDrawable(ColorStateList.valueOf(0x22a9d8e4), null, shape(Color.WHITE, 18)));
            participationAction(row, choice.label, () -> vote(target));
            add(content, row, index == 0 ? 16 : 7, -1);
        }
        long displayed = (post.pollVotes > 0 ? post.pollVotes : total - (selected >= 0 ? 1 : 0)) + (selected >= 0 ? 1 : 0);
        String voters = context.getString(R.string.live_poll_votes, NumberFormat.getIntegerInstance(locale).format(displayed));
        if (selected >= 0) {
            voters += " · " + context.getString(R.string.live_poll_voted);
        }
        copy(content, voters, 11, 0xffbbc6cb, 500, 1.5f, 10);
    }

    private void vote(int choice) {
        if (reading.vote(post.id) != choice) {
            reading.vote(post.id, choice);
            refresh.run();
        }
    }

    private void collection() {
        List<FeedData.Book> books = post.slides.get(0).books;
        if (page > 0 && page <= books.size()) {
            FeedData.Book book = books.get(page - 1);
            LinearLayout group = new LinearLayout(context);
            group.setGravity(Gravity.CENTER_VERTICAL);
            ImageView cover = image(slide.cover.isEmpty() ? book.image : slide.cover, 6, ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams coverSize = new LinearLayout.LayoutParams(dp(80), dp(120));
            coverSize.setMarginEnd(dp(14));
            group.addView(cover, coverSize);
            LinearLayout copy = new LinearLayout(context);
            copy.setOrientation(LinearLayout.VERTICAL);
            group.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            add(copy, pill(context.getString(R.string.live_format_collection), formatIcon(post.format), INK, GLASS, 10, 20), 0, -2);
            heading(copy, title(), 28, 10);
            copy(copy, book.meta, 16, 0xffd4dce2, 500, 1.5f, 9);
            add(content, group, 0, -1);
            String description = book.description;
            if (description.isEmpty()) {
                description = !book.meta.isEmpty() && slide.body.startsWith(book.meta)
                        ? slide.body.substring(book.meta.length()).trim() : slide.body;
            }
            copy(content, description, 18, PROSE, 1.5f, 14);
            return;
        }
        add(content, pill(context.getString(R.string.live_format_collection), formatIcon(post.format), INK, GLASS, 10, 20), 0, -2);
        heading(content, title(), 28, 10);
        copy(content, slide.body, 18, PROSE, 1.5f, 12);
        for (int index = 0; index < books.size() && index + 1 < post.slides.size(); index++) {
            FeedData.Book book = books.get(index);
            int target = index + 1;
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(76));
            row.setPadding(dp(12), dp(8), dp(12), dp(8));
            GradientDrawable surface = shape(0x14cad7df, 18);
            surface.setStroke(Math.max(1, dp(.5f)), 0x12ffffff);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22a9d8e4), surface, null));
            ImageView cover = image(book.image.isEmpty() ? post.cover : book.image, 9, ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams coverSize = new LinearLayout.LayoutParams(dp(42), dp(56));
            coverSize.setMarginEnd(dp(10));
            row.addView(cover, coverSize);
            LinearLayout copy = new LinearLayout(context);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy(copy, book.title, 19, INK, 650, 1.3f, 0);
            copy(copy, book.meta, 14, 0xffc9d0d3, 500, 1.4f, 3);
            row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(icon(R.drawable.identity_ic_arrow, ACCENT), new LinearLayout.LayoutParams(dp(15), dp(15)));
            interactive(row, book.title, () -> openSlide.accept(target));
            add(content, row, index == 0 ? 14 : 8, -1);
        }
    }

    private void thought() {
        String format = context.getString("record".equals(post.format) ? R.string.live_format_quote : R.string.live_format_thought);
        LinearLayout tag = pill(format, formatIcon("thought"), 0xffe1e8eb, GLASS, 10, 20);
        LinearLayout.LayoutParams tagPosition = new LinearLayout.LayoutParams(-2, -2);
        tagPosition.gravity = Gravity.CENTER_HORIZONTAL;
        content.addView(tag, tagPosition);
        boolean hasTitle = !slide.title.isEmpty();
        TextView quote = caveat(hasTitle ? slide.title : slide.body,
                Math.max(37, Math.min(48, heightPercentage(.058f))), 0xffe6d0aa, 1.08f);
        if (Build.VERSION.SDK_INT >= 28) {
            quote.setAccessibilityHeading(true);
        }
        linkHeading(quote);
        add(content, quote, 14, -1);
        if (hasTitle && !slide.body.isEmpty()) {
            TextView extra = "cinematic".equals(post.presentation) ? label(slide.body, 16, 0xffb8c1cb, 500, 1.5f)
                    : caveat(slide.body, Math.max(25, Math.min(31, heightPercentage(.037f))), 0xffd3dcdb, 1.2f);
            extra.setGravity(Gravity.CENTER);
            add(content, extra, 18, -1);
        }
        if (!slide.quote.isEmpty()) {
            add(content, caveat(slide.quote, 28, 0xffd3dcdb, 1.2f), 22, -1);
        }
    }

    private TextView caveat(String value, int size, int color, float line) {
        TextView view = label(value, size, color, 500, line);
        view.setTypeface(context.getResources().getFont(R.font.wall_quote_caveat));
        view.setFontVariationSettings("'wght' 500");
        LiveMetrics.lineHeight(view, line);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private void guide() {
        for (int index = 1; index < post.slides.size(); index++) {
            int target = index;
            String title = post.slides.get(index).title;
            FrameLayout step = new FrameLayout(context);
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(58));
            TextView numeral = label(Integer.toString(index), 16, ACCENT, 700, 1.1f);
            numeral.setGravity(Gravity.CENTER);
            numeral.setBackground(shape(0x20a9d8e4, 15));
            LinearLayout.LayoutParams marker = new LinearLayout.LayoutParams(dp(29), dp(29));
            marker.setMarginEnd(dp(12));
            row.addView(numeral, marker);
            row.addView(label(title, 19, INK, 600, 1.4f), new LinearLayout.LayoutParams(0, -2, 1));
            step.addView(row, new FrameLayout.LayoutParams(-1, -2));
            if (index + 1 < post.slides.size()) {
                View connector = new View(context);
                connector.setBackgroundColor(0x3aa9d8e4);
                FrameLayout.LayoutParams line = new FrameLayout.LayoutParams(Math.max(1, dp(1)), dp(15), Gravity.START | Gravity.BOTTOM);
                line.setMarginStart(dp(14));
                step.addView(connector, line);
            }
            interactive(step, index + ".  " + title, () -> openSlide.accept(target));
            add(content, step, index == 1 ? 20 : 0, -1);
        }
    }

    private void perspectives() {
        String format = page == 0 ? context.getString(R.string.live_format_perspectives) : slide.label;
        int chipSize = perspectiveSize(.018f, 12, 17);
        LinearLayout tag = pill(format, 0, 0xffe1e9ff, 0x248a9bff, chipSize, 10);
        tag.setPadding(dp(10), dp(4), dp(10), dp(4));
        add(content, tag, 0, -2);
        int titleSize = page == 0 ? perspectiveSize(.049f, 30, 47) : perspectiveSize(.04f, 26, 39);
        TextView title = heading(content, title(), titleSize, 9);
        title.setLetterSpacing(-.6f / titleSize);
        LiveMetrics.lineHeight(title, 1.16f);
        int size = perspectiveSize(.0235f, 18, 22);
        copy(content, slide.body, size, 0xffe8ecf5, 400, 1.42f, 9);
        for (FeedData.Section section : slide.sections) {
            copy(content, section.title, size, 0xffe6efff, 700, 1.4f, 16);
            copy(content, section.text, size, 0xffd0d9e7, 400, 1.5f, 5);
        }
        if (slide.sections.isEmpty()) {
            list(slide.items, "bullets", size, PERSPECTIVE);
        }
        copy(content, slide.argument, size, 0xffe8ecf5, 400, 1.42f, 9);
        if (slide.sections.isEmpty()) {
            copy(content, slide.quote, size, 0xffe8ecf5, 400, 1.42f, 12);
        }
        if (page == 0) {
            int hintSize = perspectiveSize(.022f, 15, 21);
            TextView hint = label(context.getString(R.string.live_perspectives_hint), hintSize, 0xffadbcd3, 400, 1.4f);
            hint.setTypeface(font, Typeface.ITALIC);
            hint.setFontVariationSettings("'wght' 400");
            LiveMetrics.lineHeight(hint, 1.4f);
            add(content, hint, 15, -1);
        } else if (post.perspectives.size() == 2) {
            perspectiveBallot(size);
        }
    }

    private int perspectiveSize(float fraction, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, Math.round(cardHeight * fraction)));
    }

    private void perspectiveBallot(int size) {
        int side = page - 1;
        int vote = reading.vote(post.id);
        boolean chosen = vote == side;
        LinearLayout ballot = new LinearLayout(context);
        ballot.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout option = new LinearLayout(context);
        option.setGravity(Gravity.CENTER_VERTICAL);
        option.setMinimumHeight(dp(perspectiveSize(.064f, 46, 62)));
        option.setPadding(0, dp(4), 0, dp(4));
        ImageView radio = icon(R.drawable.space_ui_check, Color.WHITE);
        radio.setPadding(dp(3), dp(3), dp(3), dp(3));
        radio.setImageAlpha(chosen ? 255 : 0);
        GradientDrawable circle = shape(chosen ? PERSPECTIVE : Color.TRANSPARENT, 11);
        circle.setStroke(dp(2), PERSPECTIVE);
        radio.setBackground(circle);
        LinearLayout.LayoutParams radioSize = new LinearLayout.LayoutParams(dp(22), dp(22));
        radioSize.setMarginEnd(dp(12));
        option.addView(radio, radioSize);
        String choice = context.getString(R.string.live_perspective_vote);
        String selected = context.getString(R.string.live_perspective_selected);
        TextView caption = label(chosen ? selected : choice, size, 0xffeff3fc, 650, 1.4f);
        // The reference keeps the intrinsic height of the longer, unselected caption.
        TextView spacer = label(choice, size, 0xffeff3fc, 650, 1.4f);
        spacer.setVisibility(View.INVISIBLE);
        spacer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout text = new FrameLayout(context);
        text.addView(spacer, new FrameLayout.LayoutParams(-1, -2));
        text.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL));
        option.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        option.setSelected(chosen);
        participationAction(option, chosen ? selected : choice, () -> vote(side));
        ballot.addView(option, new LinearLayout.LayoutParams(0, -2, 1));

        String result = "";
        if (vote >= 0) {
            int first = post.perspectives.get(0).votes + (vote == 0 ? 1 : 0);
            int second = post.perspectives.get(1).votes + (vote == 1 ? 1 : 0);
            int firstPercent = Math.round(100f * first / Math.max(first + second, 1));
            result = NumberFormat.getIntegerInstance(locale).format(side == 0 ? firstPercent : 100 - firstPercent) + "%";
        }
        TextView percentage = label(result, size, 0xffe7eefb, 400, 1.4f);
        percentage.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (!result.isEmpty()) {
            percentage.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        }
        percentage.setSingleLine();
        int resultWidth = (int) Math.ceil(Math.max(percentage.getPaint().measureText("0") * 3.4f,
                percentage.getPaint().measureText(result)));
        LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(resultWidth, -2);
        placement.setMarginStart(dp(8));
        ballot.addView(percentage, placement);
        add(content, ballot, cardHeight <= 700 ? 8 : 12, -1);
    }

    private void event() {
        int accent = preview ? ACCENT : EVENT;
        add(content, pill(context.getString(R.string.live_event_label), formatIcon(post.format),
                accent, GLASS, 10, 20), 0, -2);
        heading(content, title(), eventTitleSize(), preview ? 7 : 11);
        copy(content, slide.subtitle, 18, accent, 1.5f, preview ? 6 : 10);
        if (!post.eventWhen.isEmpty()) {
            renderEventDate();
        }
        if (!post.eventWhere.isEmpty()) {
            LinearLayout location = pill(post.eventWhere, R.drawable.live_pin,
                    preview ? INK : 0xfff1e3d3, Color.TRANSPARENT, 18, 0);
            add(content, location, 15, -1);
        }
        copy(content, slide.body, 19, 0xffc5cdcf, 1.6f, 12);
        if (!post.eventWhen.isEmpty() || !post.eventWhere.isEmpty()) {
            boolean attending = reading.attending(post.id);
            String state = context.getString(attending ? R.string.reading_attending : R.string.reading_attend);
            int tint = accent & 0x00ffffff;
            int fill = tint | (attending ? 0x2a000000 : 0x15000000);
            LinearLayout ticket = pill(state, attending ? R.drawable.space_ui_check
                            : dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                    preview ? ACCENT : 0xfff2d4af, fill, 17, 20);
            ticket.setPadding(dp(15), dp(9), dp(15), dp(9));
            GradientDrawable outline = shape(fill, 20);
            outline.setStroke(Math.max(1, dp(.5f)), tint | (preview ? 0x38000000 : 0x65000000));
            ticket.setBackground(outline);
            ticket.setSelected(attending);
            participationAction(ticket, state, () -> {
                reading.toggleAttendance(post.id);
                refresh.run();
            });
            add(content, ticket, 17, -2);
        }
    }

    private void renderEventDate() {
        try {
            LocalDateTime date = LocalDateTime.parse(post.eventWhen);
            LinearLayout when = new LinearLayout(context);
            String zone = "Europe/Moscow".equals(post.eventZone) ? context.getString(R.string.live_moscow_time) : post.eventZone;
            datePart(when, date.format(DateTimeFormatter.ofPattern(locale.getLanguage().equals("ru") ? "d MMMM" : "MMMM d", locale)),
                    date.format(DateTimeFormatter.ofPattern("EEEE", locale)), 0);
            datePart(when, date.format(DateTimeFormatter.ofPattern("HH:mm", locale)), zone, 26);
            add(content, when, 18, -1);
        } catch (DateTimeParseException invalid) {
            copy(content, post.eventWhen.replace('T', ' '), 20, 0xfff8f3ec, 1.3f, 18);
        }
    }

    private void datePart(LinearLayout row, String value, String detail, int margin) {
        LinearLayout part = new LinearLayout(context);
        part.setOrientation(LinearLayout.VERTICAL);
        copy(part, value, 20, 0xfff8f3ec, 700, 1.3f, 0);
        copy(part, detail, 11, 0xffa8b4b9, 1.4f, 3);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
        position.setMarginStart(dp(margin));
        row.addView(part, position);
    }

    private int heightPercentage(float scale) {
        float webHeight = LiveMetrics.reference(context.getResources().getConfiguration().screenHeightDp);
        return Math.round(webHeight * scale);
    }

    private int eventTitleSize() {
        float width = LiveMetrics.reference(context.getResources().getConfiguration().screenWidthDp) - 124;
        return Math.max(26, Math.min(34, Math.round(width * .084f)));
    }

    private int titleSize() {
        return Math.max(25, Math.min(32, heightPercentage(.038f)));
    }

    private String title() {
        return slide.title.isEmpty() ? post.title : slide.title;
    }

    private TextView heading(LinearLayout parent, String value, int size, int top) {
        int headingSize = preview ? Math.min(23, size) : size;
        TextView view = label(value, headingSize, INK, 750, 1.2f);
        view.setLetterSpacing(-.7f / headingSize);
        if (Build.VERSION.SDK_INT >= 28) {
            view.setAccessibilityHeading(true);
        }
        if (!value.isEmpty()) {
            linkHeading(view);
            add(parent, view, top, -1);
        }
        return view;
    }

    private void linkHeading(TextView view) {
        if (enterFocus != null) {
            view.setFocusable(true);
            view.setOnClickListener(ignored -> enterFocus.run());
        }
    }

    private void copy(LinearLayout parent, String value, int size, int color, float line, int top) {
        copy(parent, value, size, color, 500, line, top);
    }

    private void copy(LinearLayout parent, String value, int size, int color, int weight, float line, int top) {
        if (!value.isEmpty()) {
            add(parent, label(value, size, color, weight, line), top, -1);
        }
    }

    private TextView label(String value, int size, int color, int weight, float line) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(color);
        LiveMetrics.style(view, size, weight);
        LiveMetrics.lineHeight(view, line);
        return view;
    }

    private LinearLayout pill(String value, int resource, int color, int fill, int size, int radius) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (fill != Color.TRANSPARENT) {
            row.setBackground(shape(fill, radius));
            row.setPadding(dp(9), dp(5), dp(9), dp(5));
        }
        if (resource != 0) {
            int mark = dp(size <= 11 ? 13 : 16);
            LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(mark, mark);
            markSize.setMarginEnd(dp(6));
            row.addView(icon(resource, color), markSize);
        }
        row.addView(label(value, size, color, 650, 1.3f));
        return row;
    }

    private ImageView icon(int resource, int color) {
        ImageView mark = new ImageView(context);
        mark.setImageResource(resource);
        mark.setColorFilter(color);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return mark;
    }

    private ImageView image(String name, int radius, ImageView.ScaleType scale) {
        ImageView image = new ImageView(context);
        image.setScaleType(scale);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int resource = name.isEmpty() ? 0 : DemoResources.drawable(name);
        if (resource != 0) {
            Drawable art = context.getDrawable(resource);
            image.setImageDrawable(art);
            image.setBackground(shape(Color.TRANSPARENT, radius));
            image.setClipToOutline(true);
        } else {
            image.setImageResource(R.drawable.space_ui_note);
            image.setColorFilter(ACCENT);
            image.setBackground(shape(0x36a9d8e4, radius));
        }
        return image;
    }

    private void participationAction(View view, String label, Runnable press) {
        if (!canParticipate.getAsBoolean()) {
            view.setEnabled(false);
            view.setContentDescription(label);
            view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            return;
        }
        interactive(view, label, () -> {
            if (canParticipate.getAsBoolean()) {
                press.run();
            }
        });
    }

    private void interactive(View view, String label, Runnable press) {
        view.setContentDescription(label);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        view.setFocusable(true);
        view.setOnClickListener(ignored -> press.run());
    }

    private void add(LinearLayout destination, View view, int top, int width) {
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(width, -2);
        position.topMargin = dp(top);
        destination.addView(view, position);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(float value) {
        return LiveMetrics.pixels(context, value);
    }

    private static int formatLabel(String format) {
        switch (format) {
            case "checklist": return R.string.live_format_checklist;
            case "poll": return R.string.live_format_poll;
            case "serial": return R.string.live_format_serial;
            case "guide": return R.string.live_format_guide;
            case "record": return R.string.live_format_record;
            default: return R.string.live_format_longread;
        }
    }

    private static int formatIcon(String format) {
        switch (format) {
            case "checklist": return R.drawable.space_ui_check;
            case "poll": return R.drawable.space_ui_list;
            case "perspectives":
            case "guide": return R.drawable.reading_saved_compass;
            case "serial": return R.drawable.space_ui_layers;
            case "collection": return R.drawable.identity_ic_bookmark;
            case "thought": return dev.enodia.spaces.ui.R.drawable.dashboard_icon_sparkle;
            case "event": return R.drawable.live_calendar;
            default: return R.drawable.space_ui_note;
        }
    }
}
