package dev.enodia.spaces.demo;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.feed.PublicationCard;
import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.menu.ConceptPopup;

import static dev.enodia.spaces.demo.ReadingWidgets.LIBRARY_BACKGROUND;
import static dev.enodia.spaces.demo.ReadingWidgets.LIBRARY_SURFACE;
import static dev.enodia.spaces.demo.ReadingWidgets.PANEL;
import static dev.enodia.spaces.demo.ReadingWidgets.PRIMARY;
import static dev.enodia.spaces.demo.ReadingWidgets.SECONDARY;
import static dev.enodia.spaces.demo.SavedLibraryFlow.postReference;

final class ReadingFlow {
    interface Host {
        void back();
        void render();
        void open(String route);
        void openMessage(String conversationId, String messageId);

        default boolean canShowPublication(FeedData.Post post) {
            return true;
        }

        default boolean canParticipate(FeedData.Post post) {
            return post != null && canShowPublication(post) && !"space".equals(post.sourceKind);
        }

        default boolean isOwnPublication(FeedData.Post post) {
            return false;
        }

        default void previewDiscussion(String id) {
            open("discussion:" + id);
        }

        default void openPublicationSource(FeedData.Post post) {
            open("post:" + post.id);
        }

        default IdentityPresentation publicationIdentity(String kind, String id) {
            return null;
        }

        default String commentAuthorName() {
            return "";
        }

        void showPhoto(String title, String key);

        default boolean supportsPublicationForwarding() {
            return false;
        }

        default void forwardPublication(FeedData.Post post) {
        }
    }

    private final Context context;
    private final FeedData data;
    private final ReadingSession reading;
    private final SavedSession saved;
    private final Host host;
    private final ReadingWidgets widgets;
    private final ReadingPage layout;
    private final SavedLibraryFlow library;
    private final DiscussionFlow discussions;

    ReadingFlow(Context context, FeedData data, ReadingSession reading, SavedSession saved, Host host) {
        this.context = context;
        this.data = data;
        this.reading = reading;
        this.saved = saved;
        this.host = host;
        this.widgets = new ReadingWidgets(context, host::publicationIdentity);
        this.layout = new ReadingPage(context, reading, host, widgets);
        this.library = new SavedLibraryFlow(context, data, reading, saved, host, widgets,
                id -> publicationCard(id, false, true), this::openPublication);
        this.discussions = new DiscussionFlow(context, reading, host, widgets);
    }

    View saved() {
        return library.view();
    }

    void save(View anchor, SavedSession.Reference reference, String title, String body) {
        library.save(anchor, reference, title, body);
    }

    View discussion(String id) {
        return discussions.view(requirePost(id));
    }

    Dialog discussionPreview(String id) {
        return discussions.preview(requirePost(id));
    }

    Dialog photoPreview(String title, String key) {
        ImageView photo = new ImageView(context);
        photo.setImageDrawable(widgets.drawable(key));
        photo.setAdjustViewBounds(true);
        int availableHeight = context.getResources().getConfiguration().screenHeightDp;
        photo.setMaxHeight(widgets.dp(Math.max(80, availableHeight - 140)));
        photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        photo.setContentDescription(title);
        return new AlertDialog.Builder(context).setTitle(title).setView(photo)
                .setPositiveButton(R.string.close, null).create();
    }

    View live() {
        return live(false);
    }

    View liveFocus() {
        return live(true);
    }

    private View live(boolean focused) {
        List<FeedData.Post> available = new ArrayList<>();
        String activeId = focused ? reading.liveFocusPost() : reading.liveFeedAnchor();
        int active = 0;
        for (FeedData.Post post : data.live) {
            if (host.canShowPublication(post)) {
                if (post.id.equals(activeId)) {
                    active = available.size();
                }
                available.add(post);
            }
        }
        if (available.isEmpty()) {
            return feed("live-empty", widgets.get(R.string.reading_live), available);
        }
        if (!focused) {
            int offset = activeId.equals(available.get(active).id) ? reading.liveFeedTop() : 0;
            return liveFeed(available, active, offset);
        }
        selectLivePost(available.get(active).id, true);
        return liveCard(available, active, true, false);
    }

    private View liveFeed(List<FeedData.Post> available, int anchor, int offset) {
        LinearLayout screen = widgets.column();
        screen.setBackgroundColor(0xff111315);
        screen.addView(liveHeader(available.get(0)), new LinearLayout.LayoutParams(-1, widgets.livePx(76)));
        LiveViewport.FeedList feed = new LiveViewport.FeedList(context);
        feed.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return available.size();
            }

            @Override
            public FeedData.Post getItem(int position) {
                return available.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View recycled, ViewGroup parent) {
                FeedData.Post post = getItem(position);
                View row = recycled;
                if (row == null || !post.id.equals(row.getTag())) {
                    row = liveCard(available, position, false, false);
                    row.setTag(post.id);
                }
                int height = Math.max(1, parent.getMeasuredHeight() - parent.getPaddingBottom());
                ViewGroup.LayoutParams size = row.getLayoutParams();
                if (size == null || size.height != height) {
                    row.setLayoutParams(new AbsListView.LayoutParams(-1, height));
                }
                return row;
            }
        });
        screen.addView(feed, new LinearLayout.LayoutParams(-1, 0, 1f));
        feed.setSelectionFromTop(anchor, offset);
        feed.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(AbsListView view, int state) {
            }

            @Override
            public void onScroll(AbsListView view, int first, int visible, int total) {
                View firstCard = view.getChildAt(0);
                if (firstCard == null || visible == 0 || first >= available.size()) {
                    return;
                }
                reading.liveFeedPosition(available.get(first).id, firstCard.getTop());
                int active = visible > 1 && firstCard.getBottom() < (view.getHeight() - view.getPaddingBottom()) / 2 ? first + 1 : first;
                reading.livePost(available.get(active).id);
            }
        });
        return screen;
    }

    private View liveCard(List<FeedData.Post> available, int index, boolean focused, boolean openedPublication) {
        FeedData.Post post = available.get(index);
        int page = Math.min(reading.page(post.id), post.slides.size() - 1);
        FeedData.Slide slide = post.slides.get(page);

        LiveViewport viewport = new LiveViewport(context, index, available.size(), page, post.slides.size(),
                focused ? direction -> {
                    selectLivePost(available.get(index + direction).id, true);
                    host.render();
                } : null, direction -> page(post.id, page + direction));
        boolean edgeToEdge = focused || LiveContent.isThought(post);
        viewport.setBackground(widgets.liveShape(livePaper(post), edgeToEdge ? 0 : 24));
        viewport.setClipToOutline(!edgeToEdge);
        View card = viewport;
        if (!focused) {
            FrameLayout item = new FrameLayout(context);
            FrameLayout deck = new FrameLayout(context);
            FrameLayout.LayoutParams placement = new FrameLayout.LayoutParams(-1, -1);
            placement.setMargins(edgeToEdge ? 0 : widgets.livePx(16), widgets.livePx(12),
                    edgeToEdge ? 0 : widgets.livePx(12), widgets.livePx(12));
            item.addView(deck, placement);
            if (!edgeToEdge && !"perspectives".equals(post.format)) {
                View shadowCard = new View(context);
                shadowCard.setBackground(widgets.liveShape(0xff25292d, 24));
                FrameLayout.LayoutParams under = new FrameLayout.LayoutParams(-1, -1);
                under.setMargins(widgets.livePx(10), widgets.livePx(12), 0, widgets.livePx(12));
                deck.addView(shadowCard, under);
            }
            FrameLayout.LayoutParams cardPlacement = new FrameLayout.LayoutParams(-1, -1);
            cardPlacement.setMarginEnd(edgeToEdge ? 0 : widgets.livePx(4));
            deck.addView(viewport, cardPlacement);
            viewport.setOnClickListener(view -> {
                reading.livePost(post.id);
                host.open("live-focus");
            });
            card = item;
        }
        LiveArt artwork = liveBackdrop(viewport, post, slide, page);
        boolean narrow = LiveMetrics.reference(context.getResources().getConfiguration().screenWidthDp) < 360;
        int inset = narrow ? 16 : 20;
        int right = narrow ? 66 : 72;
        boolean update = "update".equals(post.format);
        boolean perspective = "perspectives".equals(post.format);
        float cardHeight = liveCardHeight(focused);
        boolean collection = "collection".equals(post.format);
        if (update) {
            inset = 23;
            right = 73;
        } else if (perspective) {
            inset = Math.max(20, Math.min(32, Math.round(cardHeight * .032f)));
            right = 76;
        }
        LinearLayout pageLayout = widgets.column();
        pageLayout.addView(liveSource(post, focused), new LinearLayout.LayoutParams(-1, -2));
        ScrollView caption = new ScrollView(context);
        caption.setFillViewport(true);
        caption.setVerticalScrollBarEnabled(false);
        caption.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout captionBody = widgets.column();
        captionBody.setGravity(Gravity.BOTTOM);
        View slides = liveSlides(post, page);
        int bottom = liveCaptionBottom(post, focused, slides != null);
        captionBody.setPadding(widgets.livePx(inset), widgets.livePx(perspective ? 16 : 14), widgets.livePx(right), widgets.livePx(bottom));
        if (!focused) {
            captionBody.setOnClickListener(view -> viewport.performClick());
            captionBody.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        String fullRoute = "article:" + post.id;
        View copy = new LiveContent(context, post, page, reading, target -> page(post.id, target),
                host::render, () -> host.open(fullRoute), focused ? null : viewport::performClick,
                cardHeight, false, () -> host.canParticipate(post)).create();
        captionBody.addView(copy, new LinearLayout.LayoutParams(-1, -2));
        caption.addView(captionBody, new ScrollView.LayoutParams(-1, -2));
        pageLayout.addView(caption, new LinearLayout.LayoutParams(-1, 0, 1f));
        String captionKey = openedPublication ? publicationOffset(post.id, page)
                : (focused ? "live-focus-caption:" : "live-caption:") + post.id + ':' + page;
        int captionOffset = reading.offset(captionKey);
        int[] captionPosition = new int[2];
        int[] artworkPosition = new int[2];
        Runnable alignFrost = () -> {
            if (artwork != null) {
                copy.getLocationInWindow(captionPosition);
                artwork.getLocationInWindow(artworkPosition);
                artwork.alignWithCaption(Math.max(caption.getTop(), captionPosition[1] - artworkPosition[1]));
            }
        };
        caption.post(() -> {
            caption.scrollTo(0, captionOffset);
            alignFrost.run();
        });
        copy.addOnLayoutChangeListener((view, left, top, width, height, oldLeft, oldTop, oldWidth, oldHeight) -> alignFrost.run());
        caption.setOnScrollChangeListener((view, x, y, lastX, lastY) -> {
            reading.offset(captionKey, y);
            alignFrost.run();
        });

        if (slides != null) {
            LinearLayout.LayoutParams slidePlacement = new LinearLayout.LayoutParams(-1, -2);
            int slideBottom = update ? 29 : perspective ? 36 : collection ? 12 : focused ? 44 : 48;
            slidePlacement.setMargins(widgets.livePx(inset), 0, widgets.livePx(right), widgets.livePx(slideBottom));
            pageLayout.addView(slides, slidePlacement);
        }
        viewport.addView(pageLayout, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams railPosition = new FrameLayout.LayoutParams(widgets.livePx(44), -2, Gravity.END | Gravity.BOTTOM);
        railPosition.setMarginEnd(widgets.livePx(narrow ? 8 : 11));
        railPosition.bottomMargin = widgets.livePx(36);
        viewport.addView(liveActions(post), railPosition);
        viewport.setScrollTargets(caption, copy, slides);
        return card;
    }

    private void selectLivePost(String id, boolean focused) {
        if (focused) {
            reading.liveFocusPost(id);
        } else {
            reading.livePost(id);
        }
    }

    private View liveHeader(FeedData.Post first) {
        FrameLayout chrome = new FrameLayout(context);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(widgets.livePx(22), widgets.livePx(4), widgets.livePx(22), widgets.livePx(8));
        LinearLayout.LayoutParams brandPosition = new LinearLayout.LayoutParams(widgets.livePx(26), widgets.livePx(26));
        brandPosition.setMarginEnd(widgets.livePx(9));
        header.addView(widgets.libraryGlyph(dev.enodia.spaces.ui.R.drawable.dashboard_telegram_mark, 0), brandPosition);
        LinearLayout title = widgets.column();
        TextView brand = widgets.text("Telegram", 17, LiveContent.INK, true);
        brand.setIncludeFontPadding(false);
        title.addView(brand);
        TextView label = widgets.text(widgets.get(R.string.reading_live), 9, 0xffa4acb1, false);
        label.setIncludeFontPadding(false);
        LinearLayout.LayoutParams labelPosition = new LinearLayout.LayoutParams(-1, -2);
        labelPosition.topMargin = widgets.livePx(2);
        title.addView(label, labelPosition);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        View compose = liveChromeAction(dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                R.string.compose_create, view -> host.open("compose-publication"));
        header.addView(compose, new LinearLayout.LayoutParams(widgets.livePx(50), widgets.livePx(50)));
        View menu = liveChromeAction(R.drawable.space_ui_more, R.string.live_menu, anchor ->
                ConceptPopup.choose(context, anchor, widgets.get(R.string.reading_live),
                        new String[] {widgets.get(R.string.compose_create), widgets.get(R.string.live_telegram_update),
                                widgets.get(R.string.home_home_title)},
                        new int[] {dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                                dev.enodia.spaces.ui.R.drawable.dashboard_icon_send, R.drawable.space_ui_home},
                        null, -1, selection -> {
                            if (selection == 0) {
                                host.open("compose-publication");
                            } else if (selection == 1) {
                                reading.livePost(first.id);
                                reading.page(first.id, 0);
                                reading.offset("live-focus-caption:" + first.id + ":0", 0);
                                host.open("live-focus");
                            } else {
                                host.open("home");
                            }
                        }));
        LinearLayout.LayoutParams menuPosition = new LinearLayout.LayoutParams(widgets.livePx(50), widgets.livePx(50));
        menuPosition.setMarginStart(widgets.livePx(8));
        header.addView(menu, menuPosition);
        chrome.addView(header, new FrameLayout.LayoutParams(-1, -1));
        View separator = new View(context);
        separator.setBackgroundColor(0x1ae0ebf0);
        chrome.addView(separator, new FrameLayout.LayoutParams(-1, Math.max(1, widgets.livePx(.5f)), Gravity.BOTTOM));
        return chrome;
    }

    private ImageView liveChromeAction(int glyph, int description, View.OnClickListener onPress) {
        ImageView mark = widgets.libraryGlyph(glyph, LiveContent.INK);
        mark.setPadding(widgets.livePx(9), widgets.livePx(9), widgets.livePx(9), widgets.livePx(9));
        mark.setBackground(widgets.liveTouch(0x6b191c1f, 25));
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        mark.setFocusable(true);
        mark.setContentDescription(widgets.get(description));
        mark.setOnClickListener(onPress);
        return mark;
    }

    private void saveLiveChecklist(FeedData.Post post) {
        boolean added = saved.saveChecklist(post.id, post.title, post.slides.get(0).items);
        android.widget.Toast.makeText(context,
                added ? R.string.live_checklist_saved : R.string.live_checklist_already_saved,
                android.widget.Toast.LENGTH_SHORT).show();
    }

    private void saveLiveFragment(FeedData.Post post) {
        int page = Math.max(0, Math.min(reading.page(post.id), post.slides.size() - 1));
        SavedSession.Reference reference = new SavedSession.Reference(
                SavedSession.Source.NOTE, post.id, Integer.toString(page));
        SavedSession.Item existing = saved.find(reference);
        if (existing != null) {
            library.showLiveFragment(existing);
            return;
        }

        FeedData.Slide slide = post.slides.get(page);
        List<String> paragraphs = new ArrayList<>();
        if (!post.eventWhen.isEmpty() || !post.eventZone.isEmpty() || !post.eventWhere.isEmpty()) {
            List<String> details = new ArrayList<>();
            appendFragmentText(details, fragmentEventDate(post.eventWhen));
            appendFragmentText(details, post.eventZone);
            appendFragmentText(details, post.eventWhere);
            appendFragmentText(paragraphs, String.join(" · ", details));
        }
        appendFragmentText(paragraphs, slide.body);
        appendFragmentText(paragraphs, slide.argument);
        appendFragmentText(paragraphs, slide.quote);
        for (FeedData.Section section : slide.sections) {
            appendFragmentText(paragraphs, section.title + "\n" + section.text);
        }
        for (String item : slide.items) {
            appendFragmentText(paragraphs, item);
        }
        for (FeedData.Book book : slide.books) {
            List<String> details = new ArrayList<>(2);
            appendFragmentText(details, book.title);
            appendFragmentText(details, book.meta);
            appendFragmentText(paragraphs, String.join(": ", details));
        }
        appendFragmentText(paragraphs, post.title);
        saved.save(reference, slide.title.isEmpty() ? post.title : slide.title, String.join("\n\n", paragraphs));
        android.widget.Toast.makeText(context, R.string.live_fragment_saved, android.widget.Toast.LENGTH_SHORT).show();
    }

    private String fragmentEventDate(String value) {
        if (value.isEmpty()) {
            return value;
        }
        Locale language = widgets.locale();
        try {
            DateTimeFormatter format = DateTimeFormatter.ofPattern(
                    "ru".equals(language.getLanguage()) ? "d MMM, HH:mm" : "MMM d, h:mm a", language);
            return format.format(LocalDateTime.parse(value));
        } catch (DateTimeParseException invalid) {
            return value;
        }
    }

    private static void appendFragmentText(List<String> parts, String text) {
        if (!text.trim().isEmpty()) {
            parts.add(text);
        }
    }

    private int livePaper(FeedData.Post post) {
        if ("perspectives".equals(post.format)) {
            return 0xff0c1421;
        }
        if ("update".equals(post.format)) {
            return 0xff0a1b2c;
        }
        return 0xff111315;
    }

    private int liveCaptionBottom(FeedData.Post post, boolean focused, boolean hasSlides) {
        if ("update".equals(post.format)) {
            return 29;
        }
        if ("perspectives".equals(post.format)) {
            return 18;
        }
        if ("collection".equals(post.format)) {
            return hasSlides ? 24 : 64;
        }
        if (LiveContent.isThought(post)) {
            if ("cinematic".equals(post.presentation)) {
                return focused ? 52 : 56;
            }
            return focused ? 144 : 148;
        }
        if ("event".equals(post.format)) {
            return focused ? 68 : 72;
        }
        return hasSlides ? 20 : focused ? 44 : 48;
    }

    private LiveArt liveBackdrop(FrameLayout viewport, FeedData.Post post, FeedData.Slide slide, int page) {
        boolean perspective = "perspectives".equals(post.format);
        if (perspective && page > 0) {
            return null;
        }
        String artKey = "collection".equals(post.format) || slide.cover.isEmpty() ? post.cover : slide.cover;
        Drawable art = widgets.drawable(artKey);
        if (art == null) {
            return null;
        }
        LiveArt layer = new LiveArt(context, post, page, art);
        viewport.addView(layer, new FrameLayout.LayoutParams(-1, -1));
        return layer;
    }

    private View liveSource(FeedData.Post post, boolean focused) {
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        if (focused) {
            header.setMinimumHeight(widgets.livePx(64));
            header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[] {0xb3111315, Color.TRANSPARENT}));
            LinearLayout.LayoutParams backPlacement = new LinearLayout.LayoutParams(widgets.livePx(40), widgets.livePx(40));
            backPlacement.setMarginStart(widgets.livePx(12));
            header.addView(liveChromeAction(R.drawable.identity_ic_back, R.string.live_back_to_feed,
                    view -> host.back()), backPlacement);
        }
        header.addView(livePublisher(post, focused), new LinearLayout.LayoutParams(0, -2, 1f));
        if (focused) {
            return header;
        }
        boolean bookmarked = saved.contains(postReference(post.id));
        View more = liveChromeAction(R.drawable.space_ui_more, R.string.live_post_menu, anchor -> {
            List<String> labels = new ArrayList<>();
            List<Integer> icons = new ArrayList<>();
            List<Runnable> actions = new ArrayList<>();
            labels.add(widgets.get(R.string.live_read_full));
            icons.add(R.drawable.space_ui_note);
            actions.add(() -> host.open("article:" + post.id));
            labels.add(widgets.get(bookmarked ? R.string.reading_remove_saved : R.string.reading_save));
            icons.add(R.drawable.identity_ic_bookmark);
            actions.add(() -> {
                if (bookmarked) {
                    saved.remove(postReference(post.id));
                    host.render();
                } else {
                    savePublication(anchor, post);
                }
            });
            if ("checklist".equals(post.format) && !post.slides.get(0).items.isEmpty()) {
                labels.add(widgets.get(R.string.live_save_checklist));
                icons.add(R.drawable.space_ui_check);
                actions.add(() -> saveLiveChecklist(post));
            } else if (!"checklist".equals(post.format)) {
                labels.add(widgets.get(R.string.live_save_fragment));
                icons.add(R.drawable.space_ui_note);
                actions.add(() -> saveLiveFragment(post));
            }
            if (host.supportsPublicationForwarding()) {
                labels.add(widgets.get(R.string.reading_forward));
                icons.add(R.drawable.live_forward);
                actions.add(() -> host.forwardPublication(post));
            }
            int[] menuIcons = new int[icons.size()];
            for (int i = 0; i < menuIcons.length; i++) {
                menuIcons[i] = icons.get(i);
            }
            ConceptPopup.choose(context, anchor, post.title, labels.toArray(new String[0]), menuIcons,
                    null, -1, selection -> actions.get(selection).run());
        });
        LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(widgets.livePx(34), widgets.livePx(34));
        placement.setMarginEnd(widgets.livePx(13));
        header.addView(more, placement);
        return header;
    }

    private View livePublisher(FeedData.Post post, boolean focused) {
        boolean telegram = "update".equals(post.format);
        boolean perspective = "perspectives".equals(post.format);
        String name = telegram ? "Telegram" : post.sourceName;
        String subtitle = telegram ? widgets.get(R.string.live_updates) : post.time;
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int minimum = perspective ? livePerspectiveSize(.08f, 54, 78, focused) : 56;
        row.setMinimumHeight(widgets.livePx(focused ? 64 : minimum));
        int inset = perspective ? livePerspectiveSize(.032f, 20, 32, focused) : 15;
        row.setPadding(widgets.livePx(focused ? 6 : inset), widgets.livePx(7), 0, widgets.livePx(6));
        if (telegram || !post.sourceId.isEmpty()) {
            int avatar = perspective ? livePerspectiveSize(.048f, 32, 48, focused) : 34;
            View mark = telegram ? widgets.libraryGlyph(dev.enodia.spaces.ui.R.drawable.dashboard_telegram_mark, 0)
                    : widgets.sourceAvatar(post.sourceKind, post.sourceId, name, Math.round(LiveMetrics.projected(avatar)));
            LinearLayout.LayoutParams markPlacement = new LinearLayout.LayoutParams(widgets.livePx(avatar), widgets.livePx(avatar));
            markPlacement.setMarginEnd(widgets.livePx(9));
            row.addView(mark, markPlacement);
            if (!telegram) {
                row.setFocusable(true);
                row.setOnClickListener(view -> host.openPublicationSource(post));
            }
        }
        LinearLayout copy = widgets.column();
        LinearLayout title = new LinearLayout(context);
        title.setGravity(Gravity.CENTER_VERTICAL);
        int nameSize = perspective ? livePerspectiveSize(.02f, 14, 20, focused) : 12;
        title.addView(widgets.liveLabel(name, nameSize, LiveContent.INK, 700));
        if (telegram) {
            LinearLayout.LayoutParams markPlacement = new LinearLayout.LayoutParams(widgets.livePx(13), widgets.livePx(13));
            markPlacement.setMarginStart(widgets.livePx(4));
            title.addView(widgets.libraryGlyph(R.drawable.space_ui_check, 0xff9edcff), markPlacement);
        }
        copy.addView(title);
        if (!focused && !subtitle.isEmpty()) {
            LinearLayout.LayoutParams subtitlePlacement = new LinearLayout.LayoutParams(-1, -2);
            subtitlePlacement.topMargin = widgets.livePx(2);
            int subtitleSize = perspective ? livePerspectiveSize(.015f, 10, 14, focused) : 9;
            copy.addView(widgets.liveLabel(subtitle, subtitleSize, 0xffc3cbce, 500), subtitlePlacement);
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private View liveSlides(FeedData.Post post, int page) {
        if (post.slides.size() < 2 || ("collection".equals(post.format) && page == 0)) {
            return null;
        }
        boolean update = "update".equals(post.format);
        boolean perspectives = "perspectives".equals(post.format);
        boolean thumbnails = !("guide".equals(post.format) || perspectives || "collection".equals(post.format));
        HorizontalScrollView strip = new HorizontalScrollView(context);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setOverScrollMode(View.OVER_SCROLL_NEVER);
        strip.setFillViewport(!thumbnails);
        LinearLayout rows = new LinearLayout(context);
        rows.setGravity(thumbnails ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        strip.addView(rows, new HorizontalScrollView.LayoutParams(-2, -2));
        for (int index = 0; index < post.slides.size(); index++) {
            int target = index;
            FeedData.Slide slide = post.slides.get(index);
            FrameLayout pick = new FrameLayout(context);
            pick.setSelected(index == page);
            pick.setFocusable(true);
            pick.setContentDescription(widgets.get(R.string.live_go_to_slide, index + 1,
                    slide.title.isEmpty() ? slide.label : slide.title));
            pick.setOnClickListener(view -> page(post.id, target));
            if (thumbnails) {
                ImageView image = new ImageView(context);
                String key = update ? "live_tutorial_" + (slide.format.isEmpty() ? "title" : slide.format)
                        : slide.cover.isEmpty() ? post.cover : slide.cover;
                Drawable thumb = widgets.drawable(key);
                if (thumb == null) {
                    image.setImageResource(R.drawable.space_ui_note);
                    image.setColorFilter(LiveContent.ACCENT);
                } else {
                    image.setImageDrawable(thumb);
                }
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                pick.setBackground(widgets.liveShape(update ? 0xff15364f : 0xff23343e, update ? 8 : 12));
                pick.setClipToOutline(true);
                pick.setAlpha(index == page ? 1f : .6f);
                pick.addView(image, new FrameLayout.LayoutParams(-1, -1));
            } else {
                View dot = new View(context);
                int activeColor = perspectives ? 0xff77b4ff : LiveContent.ACCENT;
                dot.setBackground(widgets.liveShape(index == page ? activeColor : 0xff6c7a94, 8));
                pick.addView(dot, new FrameLayout.LayoutParams(widgets.livePx(7), widgets.livePx(7), Gravity.CENTER));
            }
            LinearLayout.LayoutParams choicePlacement = new LinearLayout.LayoutParams(
                    widgets.livePx(thumbnails ? update ? 36 : 43 : 28), widgets.livePx(thumbnails ? update ? 46 : 52 : 28));
            choicePlacement.setMarginEnd(widgets.livePx(thumbnails ? update ? 6 : 7 : 0));
            rows.addView(pick, choicePlacement);
            if (index == page && thumbnails) {
                pick.post(() -> {
                    if (pick.getRight() > strip.getWidth()) {
                        strip.scrollTo(pick.getRight() - strip.getWidth() + widgets.livePx(6), 0);
                    }
                });
            }
        }
        return strip;
    }

    private View liveActions(FeedData.Post post) {
        LinearLayout actions = widgets.column();
        actions.setGravity(Gravity.CENTER_HORIZONTAL);
        boolean liked = reading.liked(post);
        int likes = reading.likeCount(post);
        railAction(actions, liked ? R.drawable.live_heart_filled : R.drawable.live_heart,
                compactCount(likes), 10, widgets.get(R.string.reading_like), liked, reaction(post));
        int comments = reading.commentCount(post);
        railAction(actions, R.drawable.live_chat, compactCount(comments), 12,
                widgets.get(R.string.reading_comment_count, widgets.number(comments)), false, anchor -> host.previewDiscussion(post.id));
        if (host.supportsPublicationForwarding()) {
            railAction(actions, R.drawable.live_forward, "", 0, widgets.get(R.string.reading_forward), false,
                    anchor -> host.forwardPublication(post));
        }
        boolean bookmarked = saved.contains(postReference(post.id));
        railAction(actions, bookmarked ? R.drawable.live_bookmark_filled : R.drawable.live_bookmark, "", 0,
                widgets.get(bookmarked ? R.string.reading_choose_list : R.string.reading_save), bookmarked,
                anchor -> savePublication(anchor, post));
        return actions;
    }

    private Consumer<View> reaction(FeedData.Post post) {
        if (!host.canParticipate(post)) {
            return null;
        }
        return anchor -> {
            if (host.canParticipate(post)) {
                reading.toggleLike(post);
                host.render();
            }
        };
    }

    private void setPublicationControl(View control, Consumer<View> press) {
        control.setEnabled(press != null);
        if (press == null) {
            control.setAlpha(.60f);
        } else {
            control.setOnClickListener(press::accept);
        }
    }

    private void railAction(LinearLayout actions, int icon, String count, int countSize, String description,
                            boolean selected, Consumer<View> onPress) {
        LinearLayout button = widgets.column();
        button.setGravity(Gravity.CENTER_HORIZONTAL);
        button.setMinimumHeight(widgets.livePx(44));
        button.setContentDescription(description);
        if (!count.isEmpty() && android.os.Build.VERSION.SDK_INT >= 30) {
            button.setStateDescription(count);
        }
        button.setFocusable(true);
        button.setSelected(selected);
        setPublicationControl(button, onPress);
        int color = selected ? LiveContent.ACCENT : 0xffedf1f3;
        boolean compact = LiveMetrics.reference(
                context.getResources().getConfiguration().screenHeightDp) <= 740;
        int size = compact ? 38 : 42;
        ImageView mark = widgets.libraryGlyph(icon, color);
        int padding = Math.round((widgets.livePx(size) - widgets.livePx(23)) / 2f);
        mark.setPadding(padding, padding, padding, padding);
        mark.setBackground(widgets.liveTouch(LiveContent.GLASS, 22));
        LinearLayout.LayoutParams iconPosition = new LinearLayout.LayoutParams(widgets.livePx(size), widgets.livePx(size));
        iconPosition.gravity = Gravity.CENTER_HORIZONTAL;
        button.addView(mark, iconPosition);
        if (!count.isEmpty()) {
            TextView badge = widgets.liveLabel(count, countSize, color, 400);
            LiveMetrics.lineHeight(badge, 1.2f);
            badge.setGravity(Gravity.CENTER);
            badge.setShadowLayer(widgets.livePx(4), 0, widgets.livePx(1), 0xbb000000);
            badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams countPosition = new LinearLayout.LayoutParams(-1, -2);
            countPosition.topMargin = widgets.livePx(4);
            button.addView(badge, countPosition);
        }
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(widgets.livePx(44), -2);
        if (actions.getChildCount() > 0) {
            position.topMargin = widgets.livePx(compact ? 10 : 13);
        }
        actions.addView(button, position);
    }

    private float liveCardHeight(boolean focused) {
        int available = context.getResources().getConfiguration().screenHeightDp - (focused ? 0 : 116);
        return LiveMetrics.reference(available);
    }

    private int livePerspectiveSize(float proportion, int minimum, int maximum, boolean focused) {
        return Math.max(minimum, Math.min(maximum, Math.round(liveCardHeight(focused) * proportion)));
    }

    private String compactCount(int count) {
        if (count < 1_000) {
            return widgets.number(count);
        }
        NumberFormat format = NumberFormat.getNumberInstance(widgets.locale());
        format.setMaximumFractionDigits(1);
        return format.format(count / 1000.0) + "K";
    }

    private void savePublication(View anchor, FeedData.Post post) {
        library.save(anchor, postReference(post.id), post.title,
                post.summary.isEmpty() ? post.slides.get(0).body : post.summary);
    }

    View space(String id, String name) {
        return feed("space-feed:" + id, name, data.inSpace(id));
    }

    View wall(String role, String author) {
        List<FeedData.Post> visible = new ArrayList<>();
        for (FeedData.Post post : data.wall) {
            if (role.equals(post.context) && author.equals(post.byline)) {
                visible.add(post);
            }
        }
        return feed("wall:" + role + ":" + author, widgets.get(R.string.reading_wall), visible);
    }

    private View feed(String key, String title, List<FeedData.Post> entries) {
        View page = layout.start(key, title);
        boolean displayed = false;
        for (FeedData.Post item : entries) {
            View card = publicationCard(item.id, true);
            if (card != null) {
                layout.add(card, 12);
                displayed = true;
            }
        }
        if (!displayed) {
            layout.paragraph(widgets.get(R.string.reading_no_posts));
        }
        return page;
    }

    private static String publicationOffset(String id, int page) {
        return "publication-caption:" + id + ':' + page;
    }

    private void openPublication(FeedData.Post post, int page) {
        reading.page(post.id, page);
        reading.offset(publicationOffset(post.id, page), 0);
        host.open("post:" + post.id);
    }

    View post(String id) {
        FeedData.Post post = requirePost(id);
        if ("record".equals(post.format) && !LiveContent.isThought(post)) {
            return article(id);
        }
        return liveCard(Collections.singletonList(post), 0, true, true);
    }

    View article(String id) {
        FeedData.Post post = requirePost(id);
        if ("longread".equals(post.format)) {
            return longreadArticle(post);
        }
        if ("serial".equals(post.format)) {
            return serialReader(post);
        }
        View page = layout.start("post:" + id + ":" + reading.page(id), post.type.isEmpty() ? widgets.get(R.string.reading_live) : post.type);
        int position = Math.min(reading.page(id), post.slides.size() - 1);
        FeedData.Slide slide = post.slides.get(position);
        if (post.slides.size() > 1) {
            layout.paragraph(widgets.get(R.string.reading_page_count, position + 1, post.slides.size()));
        }
        layout.heading(slide.title.isEmpty() ? post.title : slide.title);
        if (!slide.label.isEmpty()) {
            layout.paragraph(slide.label);
        }
        List<PublicationCard.Photo> photos = position == 0 ? publicationPhotos(post) : Collections.emptyList();
        String cover = slide.cover.isEmpty() && position == 0 ? post.cover : slide.cover;
        if (photos.isEmpty() || !post.photos.contains(cover)) {
            layout.artwork(cover, 210);
        }
        layout.paragraph(slide.subtitle);
        if ("quote".equals(post.presentation) && !slide.body.isEmpty()) {
            TextView quote = widgets.text(slide.body, 25, 0xffe6d0aa, false);
            quote.setTypeface(context.getResources().getFont(R.font.wall_quote_caveat));
            layout.add(quote, 8);
        } else {
            layout.paragraph(slide.body);
        }
        slideContent(post, slide, position);
        if (post.slides.size() > 1) {
            LinearLayout navigation = new LinearLayout(context);
            if (position > 0) {
                navigation.addView(widgets.button(widgets.get(R.string.reading_previous), () -> page(id, position - 1)),
                        new LinearLayout.LayoutParams(0, widgets.dp(48), 1));
            }
            if (position + 1 < post.slides.size()) {
                navigation.addView(widgets.button(widgets.get(R.string.reading_next), () -> page(id, position + 1)),
                        new LinearLayout.LayoutParams(0, widgets.dp(48), 1));
            }
            layout.add(navigation, 6);
        }
        if (!photos.isEmpty()) {
            layout.add(PublicationCard.photoStrip(context, photos, PANEL), 8);
        }
        layout.add(publicationActions(id), 8);
        return page;
    }

    private View longreadArticle(FeedData.Post post) {
        View screen = layout.start("article:" + post.id, widgets.get(R.string.live_format_longread));
        screen.setBackgroundColor(LIBRARY_BACKGROUND);
        Drawable cover = widgets.drawable(post.cover);
        if (cover != null) {
            ImageView image = new ImageView(context);
            image.setImageDrawable(cover);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackground(widgets.liveShape(LIBRARY_SURFACE, 20));
            image.setClipToOutline(true);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            layout.body().addView(image, new LinearLayout.LayoutParams(-1, widgets.dp(168)));
        }
        List<String> metadata = new ArrayList<>();
        appendFragmentText(metadata, widgets.get(R.string.live_format_longread));
        appendFragmentText(metadata, post.sourceName);
        appendFragmentText(metadata, post.duration);
        layout.add(widgets.liveLabel(String.join(" · ", metadata), 16, LiveContent.MUTED, 500), 12);

        Typeface readingFont = context.getResources().getFont(R.font.lora);
        for (int index = 0; index < post.slides.size(); index++) {
            FeedData.Slide section = post.slides.get(index);
            String title = index == 0 && section.title.isEmpty() ? post.title : section.title;
            addLongreadText(title, 22, readingFont, 600, 20);
            addLongreadText(section.detail.isEmpty() ? section.body : section.detail, 15, readingFont, 400, 10);
            for (FeedData.Point point : section.points) {
                addLongreadText(point.label, 15, readingFont, 600, 10);
                addLongreadText(point.text, 15, readingFont, 400, 3);
            }
            if (section.detail.isEmpty()) {
                addLongreadText(section.quote, 16, readingFont, 500, 10);
                for (String item : section.items) {
                    addLongreadText("• " + item, 15, readingFont, 400, 6);
                }
            }
            for (FeedData.Section part : section.sections) {
                addLongreadText(part.title, 16, readingFont, 600, 10);
                addLongreadText(part.text, 15, readingFont, 400, 4);
            }
            if (!section.sources.isEmpty()) {
                layout.add(widgets.liveLabel(widgets.get(R.string.reading_sources), 16, LiveContent.MUTED, 600), 14);
                addLongreadText(String.join("\n", section.sources), 14, readingFont, 400, 5);
            }
        }
        layout.add(publicationActions(post.id), 16);
        return screen;
    }

    private void addLongreadText(String value, int size, Typeface font, int weight, int gap) {
        if (value.isEmpty()) {
            return;
        }
        TextView copy = widgets.text(value, size, LiveContent.TEXT, false);
        copy.setTypeface(font);
        copy.setFontVariationSettings("'wght' " + weight);
        copy.setIncludeFontPadding(false);
        LiveMetrics.lineHeight(copy, size > 18 ? 1.28f : 1.58f);
        layout.add(copy, gap);
    }

    private View serialReader(FeedData.Post post) {
        int chapter = Math.max(0, Math.min(reading.page(post.id), post.slides.size() - 1));
        FeedData.Slide slide = post.slides.get(chapter);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(widgets.livePx(22), widgets.livePx(8), widgets.livePx(22), widgets.livePx(8));
        View back = liveChromeAction(R.drawable.identity_ic_back, R.string.live_back_to_slide,
                view -> host.back());
        header.addView(back, new LinearLayout.LayoutParams(widgets.livePx(40), widgets.livePx(40)));
        TextView series = widgets.liveLabel(post.title, 20, LiveContent.TEXT, 650);
        series.setMaxLines(2);
        LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(0, -2, 1f);
        titlePosition.setMarginStart(widgets.livePx(16));
        header.addView(series, titlePosition);

        View screen = layout.start("serial-reader:" + post.id + ':' + chapter, header);
        screen.setBackgroundColor(0xff12171d);
        layout.body().setPadding(widgets.livePx(28), widgets.livePx(26), widgets.livePx(28), widgets.livePx(40));
        String chapterLabel = slide.label.isEmpty()
                ? widgets.get(R.string.live_chapter_count, chapter + 1, post.slides.size()) : slide.label;
        if (!slide.readingTime.isEmpty()) {
            chapterLabel += " · " + slide.readingTime;
        }
        addSerialText(chapterLabel, 16, 0xffa9bbc7, 400, 1.4f, 0);
        addSerialText(slide.title.isEmpty() ? post.title : slide.title, 34, LiveContent.TEXT, 750, 1.25f, 12);
        String article = slide.detail.isEmpty() ? slide.body : slide.detail;
        boolean first = true;
        for (String paragraph : article.split("\\R\\s*\\R")) {
            if (!paragraph.trim().isEmpty()) {
                addSerialText(paragraph, 22, LiveContent.TEXT, 400, 1.65f, first ? 26 : 20);
                first = false;
            }
        }
        return screen;
    }

    private void addSerialText(String text, int size, int color, int weight, float lineHeight, int top) {
        TextView copy = widgets.liveLabel(text, size, color, weight);
        LiveMetrics.lineHeight(copy, lineHeight);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
        position.topMargin = widgets.livePx(top);
        layout.body().addView(copy, position);
    }

    private void slideContent(FeedData.Post post, FeedData.Slide slide, int position) {
        if (!slide.quote.isEmpty()) {
            layout.cardText(slide.quote, "");
        }
        for (FeedData.Section section : slide.sections) {
            layout.cardText(section.title, section.text);
        }
        layout.paragraph(slide.detail);
        if (!slide.sources.isEmpty()) {
            layout.cardText(widgets.get(R.string.reading_sources), String.join("\n", slide.sources));
        }
        for (int index = 0; index < slide.items.size(); index++) {
            String marker = listMarker(post.listStyle, index);
            layout.cardText(marker + slide.items.get(index), "");
        }
        for (FeedData.Book book : slide.books) {
            layout.heading(book.title);
            layout.artwork(book.image, 156);
            layout.paragraph(book.meta);
            layout.paragraph(book.description);
        }
        if (!slide.choices.isEmpty()) {
            poll(post, slide.choices);
        }
        if (!post.perspectives.isEmpty()) {
            if (position == 0) {
                layout.paragraph(widgets.get(R.string.live_perspectives_hint));
            } else {
                perspectiveVote(post, position - 1);
            }
        }
        if (!post.eventWhere.isEmpty()) {
            layout.cardText(post.eventWhere, eventDate(post.eventWhen));
            Button attendance = widgets.button(widgets.get(reading.attending(post.id) ? R.string.reading_attending
                    : R.string.reading_attend), () -> {
                if (host.canParticipate(post)) {
                    reading.toggleAttendance(post.id);
                    host.render();
                }
            });
            attendance.setEnabled(host.canParticipate(post));
            layout.add(attendance, 8);
        }
    }

    private String listMarker(String style, int index) {
        switch (style) {
            case "numbers":
                return (index + 1) + ".  ";
            case "bullets":
                return "•  ";
            case "letters":
                String alphabet = widgets.get(R.string.compose_alphabet);
                return index < alphabet.length() ? alphabet.charAt(index) + ".  " : "•  ";
            default:
                return "✓  ";
        }
    }

    private void perspectiveVote(FeedData.Post post, int side) {
        int vote = reading.vote(post.id);
        boolean selected = vote == side;
        Button option = widgets.button(widgets.get(selected ? R.string.live_perspective_selected : R.string.live_perspective_vote), () -> {
            if (host.canParticipate(post) && reading.vote(post.id) != side) {
                reading.vote(post.id, side);
                host.render();
            }
        });
        option.setSelected(selected);
        option.setEnabled(host.canParticipate(post));
        layout.add(option, 4);
        if (vote >= 0) {
            int first = post.perspectives.get(0).votes + (vote == 0 ? 1 : 0);
            int second = post.perspectives.get(1).votes + (vote == 1 ? 1 : 0);
            int firstPercent = Math.round(100f * first / Math.max(first + second, 1));
            layout.paragraph((side == 0 ? firstPercent : 100 - firstPercent) + "%");
        }
    }

    View publicationCard(String id, boolean linkSource) {
        return publicationCard(id, linkSource, false);
    }

    private View publicationCard(String id, boolean linkSource, boolean archive) {
        FeedData.Post post = data.post(id);
        if (post == null || !host.canShowPublication(post)) {
            return null;
        }
        FeedData.Slide first = post.slides.get(0);
        boolean record = "record".equals(post.format);
        boolean thought = "thought".equals(post.format);
        if (!archive && !record && !thought && !post.format.isEmpty()) {
            return formattedPublicationCard(post, first, linkSource);
        }
        boolean quote = thought || record && "quote".equals(post.presentation);
        String title = first.title.trim();
        String excerpt = first.body.trim();
        String summary = (post.summary.isEmpty() ? post.fullText : post.summary).trim();
        if (record) {
            if (excerpt.isEmpty()) {
                excerpt = summary;
            }
            if (generatedRecordTitle(title, excerpt)) {
                title = quote ? excerpt : "";
                if (quote) {
                    excerpt = "";
                }
            }
        } else if (title.isEmpty()) {
            title = post.title.trim();
        }
        if (excerpt.isEmpty() && !quote && !record && first.items.isEmpty() && first.choices.isEmpty()) {
            excerpt = summary;
        }
        excerpt = withoutHeadingRepeat(title, excerpt);
        if (!first.quote.trim().isEmpty() && !sameCopy(first.quote, title) && !sameCopy(first.quote, excerpt)) {
            excerpt = appendBlock(excerpt, first.quote.trim());
        }
        if ("event".equals(post.format) && !first.subtitle.trim().isEmpty() && !sameCopy(first.subtitle, excerpt)) {
            excerpt = appendBlock(first.subtitle, excerpt);
        }
        if (!first.items.isEmpty()) {
            excerpt = appendBlock(excerpt, previewItems(first.items));
        } else if (!first.choices.isEmpty()) {
            List<String> options = new ArrayList<>();
            for (FeedData.Choice choice : first.choices) {
                options.add(choice.label);
            }
            excerpt = appendBlock(excerpt, previewItems(options));
        }
        if (thought) {
            title = title.replaceAll("\\s+", " ");
        }
        String format = record ? widgets.get(quote ? R.string.compose_quote : R.string.compose_record) : post.type;
        List<PublicationCard.Photo> photos = !linkSource
                && (post.format.isEmpty() || record || thought)
                ? publicationPhotos(post) : Collections.emptyList();
        if (!linkSource && photos.isEmpty() && thought) {
            // The Live copy of a thought can carry the same image as a slide cover, without wall attachments.
            String image = first.cover.isEmpty() ? post.cover : first.cover;
            photos = publicationPhotos(Collections.singletonList(image));
        }
        Drawable cover = photos.isEmpty() && (!record || !post.photos.isEmpty()) ? widgets.drawable(post.cover) : null;
        Typeface quoteTypeface = quote ? context.getResources().getFont(R.font.wall_quote_caveat) : null;
        return PublicationCard.createWall(context, publicationSource(post, linkSource, true), title, format, excerpt,
                cover, photos, PANEL, PRIMARY, SECONDARY, () -> openPublication(post, 0),
                archive ? archivePublicationActions(post.id) : publicationActions(post.id),
                quoteTypeface, thought);
    }

    private View formattedPublicationCard(FeedData.Post post, FeedData.Slide first, boolean linkSource) {
        Runnable open = () -> openPublication(post, 0);
        Runnable read = () -> {
            reading.page(post.id, 0);
            host.open("article:" + post.id);
        };
        View content = new LiveContent(context, post, 0, reading, target -> openPublication(post, target),
                host::render, read, open, liveCardHeight(false), true, () -> host.canParticipate(post)).create();
        Drawable cover = widgets.drawable(first.cover.isEmpty() ? post.cover : first.cover);
        return PublicationCard.createFormattedWall(context, publicationSource(post, linkSource, true, true), cover,
                content, PANEL, open, publicationActions(post.id));
    }

    private static boolean generatedRecordTitle(String title, String body) {
        if (title.isEmpty() || body.isEmpty()) {
            return false;
        }
        String line = body.split("\\R", 2)[0];
        int count = Math.min(80, line.codePointCount(0, line.length()));
        return sameCopy(title, body) || sameCopy(title, line.substring(0, line.offsetByCodePoints(0, count)));
    }

    private static String withoutHeadingRepeat(String title, String excerpt) {
        if (sameCopy(title, excerpt)) {
            return "";
        }
        String[] lines = excerpt.split("\\R", 2);
        return lines.length == 2 && sameCopy(title, lines[0]) ? lines[1].trim() : excerpt;
    }

    private static boolean sameCopy(String left, String right) {
        return !left.trim().isEmpty() && left.trim().replaceAll("\\s+", " ")
                .equals(right.trim().replaceAll("\\s+", " "));
    }

    private static String appendBlock(String first, String next) {
        return first.isEmpty() ? next : next.isEmpty() ? first : first + "\n\n" + next;
    }

    private static String previewItems(List<String> items) {
        return "• " + String.join("\n• ", items);
    }

    private List<PublicationCard.Photo> publicationPhotos(FeedData.Post post) {
        return publicationPhotos(post.photos);
    }

    private List<PublicationCard.Photo> publicationPhotos(List<String> images) {
        List<PublicationCard.Photo> photos = new ArrayList<>(images.size());
        for (int index = 0; index < images.size(); index++) {
            String key = images.get(index);
            Drawable artwork = widgets.drawable(key);
            if (artwork != null) {
                String description = widgets.get(R.string.reading_open_photo, index + 1, images.size());
                String title = widgets.get(R.string.reading_photo_number, index + 1, images.size());
                photos.add(new PublicationCard.Photo(artwork, description, () -> host.showPhoto(title, key)));
            }
        }
        return photos;
    }

    private View publicationSource(FeedData.Post post, boolean linkSource, boolean showTime) {
        return publicationSource(post, linkSource, showTime, false);
    }

    private View publicationSource(FeedData.Post post, boolean linkSource, boolean showTime, boolean compact) {
        if (post.sourceName.isEmpty() && (!showTime || post.time.isEmpty())) {
            return null;
        }
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(widgets.dp(12), widgets.dp(10), widgets.dp(12), widgets.dp(7));
        row.setClipChildren(false);
        row.setClipToPadding(false);
        if (!post.sourceId.isEmpty()) {
            int size = compact ? 31 : 38;
            row.addView(widgets.sourceAvatar(post.sourceKind, post.sourceId, post.sourceName, size),
                    new LinearLayout.LayoutParams(widgets.dp(size), widgets.dp(size)));
            if (linkSource) {
                row.setFocusable(true);
                row.setOnClickListener(view -> host.openPublicationSource(post));
            }
        }
        LinearLayout copy = widgets.column();
        if (!post.sourceId.isEmpty()) {
            copy.setPadding(widgets.dp(9), 0, 0, 0);
        }
        if (!post.sourceName.isEmpty()) {
            copy.addView(widgets.text(post.sourceName, compact ? 13 : 15, PRIMARY, true));
        }
        if (showTime && !post.time.isEmpty()) {
            copy.addView(widgets.text(post.time, compact ? 10 : 12, SECONDARY, false));
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    View publicationActions(String id) {
        FeedData.Post post = data.post(id);
        if (post == null) {
            return null;
        }
        HorizontalScrollView surface = new HorizontalScrollView(context);
        surface.setHorizontalScrollBarEnabled(false);
        surface.setFillViewport(true);
        surface.setTag("publication-actions:" + id);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        boolean liked = reading.liked(post);
        publicationPill(row, liked ? R.drawable.live_heart_filled : R.drawable.live_heart,
                widgets.number(reading.likeCount(post)), widgets.get(R.string.reading_like), liked, reaction(post));
        int comments = reading.commentCount(post);
        publicationPill(row, R.drawable.live_chat, widgets.number(comments),
                widgets.get(R.string.reading_comment_count, widgets.number(comments)), false, anchor -> host.previewDiscussion(id));
        boolean bookmarked = saved.contains(postReference(id));
        publicationPill(row, bookmarked ? R.drawable.live_bookmark_filled : R.drawable.live_bookmark, "",
                widgets.get(bookmarked ? R.string.reading_choose_list : R.string.reading_save), bookmarked,
                anchor -> savePublication(anchor, post));
        if (host.supportsPublicationForwarding()) {
            publicationPill(row, R.drawable.live_forward, "", widgets.get(R.string.reading_forward), false,
                    anchor -> host.forwardPublication(post));
        }
        if (!post.views.isEmpty()) {
            row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1));
            LinearLayout views = new LinearLayout(context);
            views.setGravity(Gravity.CENTER_VERTICAL);
            views.setContentDescription(widgets.get(R.string.reading_views_count, post.views));
            views.addView(widgets.libraryGlyph(R.drawable.live_eye, 0xff7e898f),
                    new LinearLayout.LayoutParams(widgets.livePx(15), widgets.livePx(15)));
            LinearLayout.LayoutParams numberPosition = new LinearLayout.LayoutParams(-2, -2);
            numberPosition.setMarginStart(widgets.livePx(4));
            views.addView(widgets.liveLabel(post.views, 11, 0xff7e898f, 400), numberPosition);
            row.addView(views);
        }
        surface.addView(row, new HorizontalScrollView.LayoutParams(-1, -2));
        return surface;
    }

    private void publicationPill(LinearLayout row, int drawable, String copy, String description,
                                 boolean selected, Consumer<View> action) {
        LinearLayout pill = new LinearLayout(context);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumHeight(widgets.livePx(36));
        pill.setPadding(widgets.livePx(7), widgets.livePx(6), widgets.livePx(7), widgets.livePx(6));
        int ink = selected ? LiveContent.ACCENT : LiveContent.TEXT;
        GradientDrawable background = widgets.liveShape(selected ? 0x1a99d6e8 : 0xff25292d, 20);
        if (selected) {
            background.setStroke(widgets.livePx(1), 0x4099d6e8);
        }
        pill.setBackground(new RippleDrawable(ColorStateList.valueOf(0x2599d6e8), background, null));
        pill.addView(widgets.libraryGlyph(drawable, ink), new LinearLayout.LayoutParams(widgets.livePx(18), widgets.livePx(18)));
        if (!copy.isEmpty()) {
            LinearLayout.LayoutParams label = new LinearLayout.LayoutParams(-2, -2);
            label.setMarginStart(widgets.livePx(5));
            pill.addView(widgets.liveLabel(copy, 13, ink, 400), label);
        }
        pill.setContentDescription(description);
        pill.setSelected(selected);
        pill.setFocusable(true);
        setPublicationControl(pill, action);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
        position.setMarginEnd(widgets.livePx(5));
        row.addView(pill, position);
    }

    private View archivePublicationActions(String id) {
        FeedData.Post post = data.post(id);
        if (post == null) {
            return null;
        }
        HorizontalScrollView surface = new HorizontalScrollView(context);
        surface.setHorizontalScrollBarEnabled(false);
        surface.setTag("publication-actions:" + id);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Button like = publicationAction(row,
                (reading.liked(post) ? "♥ " : "♡ ") + widgets.number(reading.likeCount(post)),
                widgets.get(R.string.reading_like), reaction(post));
        like.setSelected(reading.liked(post));
        publicationAction(row, widgets.get(R.string.reading_comment_count, widgets.number(reading.commentCount(post))),
                widgets.get(R.string.reading_comments), anchor -> host.previewDiscussion(id));
        boolean isSaved = saved.contains(postReference(id));
        Button save = publicationAction(row, widgets.get(isSaved ? R.string.reading_saved_status : R.string.reading_save),
                widgets.get(isSaved ? R.string.reading_choose_list : R.string.reading_save),
                anchor -> savePublication(anchor, post));
        save.setSelected(isSaved);
        if (host.supportsPublicationForwarding()) {
            publicationAction(row, widgets.get(R.string.reading_forward), widgets.get(R.string.reading_forward),
                    anchor -> host.forwardPublication(post));
        }
        if (!post.views.isEmpty()) {
            TextView views = widgets.text(post.views, 12, SECONDARY, false);
            views.setContentDescription(widgets.get(R.string.reading_views_count, post.views));
            views.setPadding(widgets.dp(6), 0, widgets.dp(6), 0);
            row.addView(views);
        }
        surface.addView(row, new HorizontalScrollView.LayoutParams(-2, -2));
        return surface;
    }

    private Button publicationAction(LinearLayout parent, String label, String description, Consumer<View> action) {
        Button button = widgets.button(label, (View.OnClickListener) null);
        setPublicationControl(button, action);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(widgets.dp(9), 0, widgets.dp(9), 0);
        button.setTextSize(13);
        button.setContentDescription(description);
        LinearLayout.LayoutParams parameters = new LinearLayout.LayoutParams(-2, widgets.dp(44));
        parameters.setMarginEnd(widgets.dp(5));
        parent.addView(button, parameters);
        return button;
    }

    private void page(String id, int position) {
        reading.page(id, position);
        host.render();
    }

    private String eventDate(String timestamp) {
        try {
            Locale locale = context.getResources().getConfiguration().getLocales().get(0);
            return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                    .withLocale(locale).format(LocalDateTime.parse(timestamp));
        } catch (DateTimeParseException invalid) {
            return timestamp.replace('T', ' ');
        }
    }

    private void poll(FeedData.Post post, List<FeedData.Choice> choices) {
        String id = post.id;
        boolean canVote = host.canParticipate(post);
        int selected = reading.vote(id);
        int count = (selected >= 0 ? 1 : 0);
        for (FeedData.Choice choice : choices) {
            count += choice.votes;
        }
        for (int index = 0; index < choices.size(); index++) {
            int choiceIndex = index;
            FeedData.Choice choice = choices.get(index);
            boolean chosen = selected == index;
            int votes = choice.votes + (chosen ? 1 : 0);
            int percent = Math.round(100f * votes / Math.max(count, 1));
            String title = (chosen ? "✓  " : "") + choice.label;
            String caption = selected < 0 ? title : title + "\n" + widgets.get(R.string.reading_vote_result, percent, votes);
            Button option = widgets.button(caption, () -> {
                if (host.canParticipate(post) && reading.vote(id) != choiceIndex) {
                    reading.vote(id, choiceIndex);
                    host.render();
                }
            });
            option.setSelected(chosen);
            option.setEnabled(canVote);
            option.setContentDescription(caption);
            layout.add(option, 6);
        }
    }

    private FeedData.Post requirePost(String id) {
        FeedData.Post post = data.post(id);
        if (post == null) {
            throw new IllegalArgumentException("Unknown publication " + id);
        }
        return post;
    }
}
