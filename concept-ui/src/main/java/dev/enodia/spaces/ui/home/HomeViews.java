package dev.enodia.spaces.ui.home;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import dev.enodia.spaces.ui.messaging.ChatAppearance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

import dev.enodia.spaces.ui.R;
import dev.enodia.spaces.ui.style.ConceptTypography;

/** Native screens whose caller supplies presentation data, localization and navigation. */
public final class HomeViews {
    public static final String BACK = "back";
    public static final String MENU = "menu";
    public static final String SHORTCUT = "shortcut";
    public static final String CUSTOMIZE = "customize";
    public static final String CUSTOMIZE_TOGGLE = "customize_toggle";
    public static final String CUSTOMIZE_SAVE = "customize_save";
    public static final String FEATURE = "feature";
    public static final String MARKET = "market";
    public static final String CATEGORY = "category";
    public static final String FILTER = "filter";
    public static final String OFFICIAL = "official";
    public static final String MINE = "mine";
    public static final String SORT = "sort";
    public static final String RESET = "reset";
    public static final String DETAIL = "detail";
    public static final String ENTRY_ACTION = "entry_action";
    public static final String FAVORITE = "favorite";
    public static final String SHARE = "share";
    public static final String MODE = "mode";
    public static final String CONNECT = "connect";
    public static final String DISCONNECT = "disconnect";
    public static final String PROMPT = "prompt";
    public static final String CONVERSATION_LINK = "conversation_link";
    public static final String MODEL_SETTINGS = "model_settings";
    public static final String ASSISTANT_CHOOSER = "assistant_chooser";

    public interface Labels {
        String value(String key);
    }

    public interface Artwork {
        Drawable drawable(String key);
    }

    public interface Actions {
        void perform(String action, String id);

        default boolean isAvailable(String action, String id) {
            return true;
        }

        default View headerAccessory(Context context) {
            return null;
        }

        default void perform(String action, String id, View anchor) {
            perform(action, id);
        }

        /** The results update in place. Retain the query without replacing the screen. */
        void search(String query);
    }

    public interface ReviewSubmission {
        void submit(String entryId, String title, String text, int rating);
    }

    public static final class Theme {
        public final int background;
        public final int surface;
        public final int raised;
        public final int text;
        public final int muted;
        public final int line;
        public final int accent;
        public final int actionFill;
        public final int actionText;
        public final int selected;

        public Theme(int background, int surface, int raised, int text, int muted, int line,
                     int accent, int actionFill, int actionText, int selected) {
            this.background = background;
            this.surface = surface;
            this.raised = raised;
            this.text = text;
            this.muted = muted;
            this.line = line;
            this.accent = accent;
            this.actionFill = actionFill;
            this.actionText = actionText;
            this.selected = selected;
        }

        public static Theme dark() {
            return new Theme(0xff111315, 0xff191c1f, 0xff25292d, 0xffe8ecee, 0xffa4acb1,
                    0x25e0ebf0, 0xff99d6e8, 0xff99d6e8, 0xff142025, 0xff24343a);
        }
    }

    public static final class Tile {
        public final String id;
        public final String title;
        public final String subtitle;
        public final String artwork;
        public final int unread;
        public final boolean canConnect;

        public Tile(String id, String title, String subtitle, String artwork) {
            this(id, title, subtitle, artwork, 0);
        }

        public Tile(String id, String title, String subtitle, String artwork, int unread) {
            this(id, title, subtitle, artwork, unread, false);
        }

        public Tile(String id, String title, String subtitle, String artwork, int unread, boolean canConnect) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.artwork = artwork;
            this.unread = unread;
            this.canConnect = canConnect;
        }
    }

    public static final class Entry {
        public final String id;
        public final String kind;
        public final String title;
        public final String tagline;
        public final String description;
        public final String artwork;
        public final String developer;
        public final boolean official;
        public final List<Line> metrics;
        public final List<String> tags;
        public final List<String> features;
        public final boolean installed;
        public final List<String> searchTerms;
        public final List<Preview> previews;
        public final List<Review> reviews;
        public final String ratingLabel;
        public final String ratingCountLabel;
        public final String markLetter;
        public final int markTint;

        public Entry(String id, String kind, String title, String tagline, String description,
                     String artwork, String developer, boolean official, List<Line> metrics,
                     List<String> tags, List<String> features, boolean installed) {
            this(id, kind, title, tagline, description, artwork, developer, official, metrics,
                    tags, features, installed, Collections.emptyList());
        }

        public Entry(String id, String kind, String title, String tagline, String description,
                     String artwork, String developer, boolean official, List<Line> metrics,
                     List<String> tags, List<String> features, boolean installed,
                     List<String> searchTerms) {
            this(id, kind, title, tagline, description, artwork, developer, official, metrics,
                    tags, features, installed, searchTerms, Collections.emptyList(),
                    Collections.emptyList(), "", "");
        }

        public Entry(String id, String kind, String title, String tagline, String description,
                     String artwork, String developer, boolean official, List<Line> metrics,
                     List<String> tags, List<String> features, boolean installed,
                     List<String> searchTerms, List<Preview> previews, List<Review> reviews,
                     String ratingLabel, String ratingCountLabel) {
            this(id, kind, title, tagline, description, artwork, developer, official, metrics,
                    tags, features, installed, searchTerms, previews, reviews, ratingLabel, ratingCountLabel, "", 0);
        }

        public Entry(String id, String kind, String title, String tagline, String description,
                     String artwork, String developer, boolean official, List<Line> metrics,
                     List<String> tags, List<String> features, boolean installed,
                     List<String> searchTerms, List<Preview> previews, List<Review> reviews,
                     String ratingLabel, String ratingCountLabel, String markLetter, int markTint) {
            this.id = id;
            this.kind = kind;
            this.title = title;
            this.tagline = tagline;
            this.description = description;
            this.artwork = artwork;
            this.developer = developer;
            this.official = official;
            this.metrics = copy(metrics);
            this.tags = copy(tags);
            this.features = copy(features);
            this.installed = installed;
            this.searchTerms = copy(searchTerms);
            this.previews = copy(previews);
            this.reviews = copy(reviews);
            this.ratingLabel = ratingLabel;
            this.ratingCountLabel = ratingCountLabel;
            this.markLetter = markLetter;
            this.markTint = markTint;
        }
    }

    public static final class Preview {
        public final String task;
        public final String answer;
        public final String suggestedAction;
        public final int tint;

        public Preview(String task, String answer, String suggestedAction, int tint) {
            this.task = task;
            this.answer = answer;
            this.suggestedAction = suggestedAction;
            this.tint = tint;
        }
    }

    public static final class Review {
        public final String title;
        public final String text;
        public final int rating;
        public final String dateLabel;

        public Review(String title, String text, int rating, String dateLabel) {
            if (rating < 1 || rating > 5) {
                throw new IllegalArgumentException("Review ratings must be between one and five stars");
            }
            this.title = title;
            this.text = text;
            this.rating = rating;
            this.dateLabel = dateLabel;
        }
    }

    public static final class Line {
        public final String label;
        public final String value;

        public Line(String label, String value) {
            this.label = label;
            this.value = value;
        }
    }

    public static final class Message {
        public final String text;
        public final String time;
        public final boolean own;
        public final List<Tile> links;

        public Message(String text, String time, boolean own) {
            this(text, time, own, Collections.emptyList());
        }

        public Message(String text, String time, boolean own, List<Tile> links) {
            this.text = text;
            this.time = time;
            this.own = own;
            this.links = copy(links);
        }
    }

    public static final class ShortcutGroup {
        public final int id;
        public final String title;
        public final List<Tile> options;
        public final boolean expanded;

        public ShortcutGroup(int id, String title, List<Tile> options, boolean expanded) {
            this.id = id;
            this.title = title;
            this.options = copy(options);
            this.expanded = expanded;
        }
    }

    private final Context context;
    private final Typeface displayTypeface;
    private final Theme theme;
    private final Labels labels;
    private final Artwork artwork;
    private final Actions actions;

    public HomeViews(Context context, Theme theme, Labels labels, Artwork artwork, Actions actions) {
        this.context = context;
        displayTypeface = ConceptTypography.family(context);
        this.theme = theme;
        this.labels = labels;
        this.artwork = artwork;
        this.actions = actions;
    }

    public View home(List<Tile> shortcuts, List<Tile> features, List<Tile> markets,
                     int scrollY, IntConsumer rememberY) {
        LinearLayout toolbar = dashboardToolbar(label("home_title"), false, "home");
        Page page = new Page(toolbar);
        page.root.addView(divider(), 1, new LinearLayout.LayoutParams(MATCH, dp(1)));
        pad(page.body, 15, 15, 15, 12);

        LinearLayout customize = row();
        customize.setMinimumHeight(dp(36));
        pad(customize, 6, 0, 2, 0);
        customize.addView(icon("sliders", theme.accent), square(13));
        TextView customizeLabel = homeText(label("customize"), 11, theme.accent, false);
        pad(customizeLabel, 5, 0, 0, 0);
        customize.addView(customizeLabel, wrap());
        customize.setTag(CUSTOMIZE);
        action(customize, CUSTOMIZE, "");
        page.body.addView(homeHeading(label("quick_access"), 16, customize), full());
        if (shortcuts.isEmpty()) {
            page.body.addView(textButton(label("add_shortcuts"), label("add_shortcuts"), CUSTOMIZE, "", true),
                    spaced(3, 0));
        } else {
            addStrip(page.body, shortcuts, SHORTCUT, true);
        }
        page.body.addView(homeHeading(label("telegram_features"), 18, null), spaced(35, 11));
        addFeatureGrid(page.body, features);
        page.body.addView(homeHeading(label("extension_market"), 18,
                iconButton("arrow", label("open_market"), MARKET, "")), spaced(30, 6));
        page.body.addView(banner(), spaced(0, 11));
        addStrip(page.body, markets, MARKET, false);
        rememberScroll(page.scroll, scrollY, rememberY);

        FrameLayout screen = new FrameLayout(context);
        screen.addView(page.root, new FrameLayout.LayoutParams(MATCH, MATCH));
        ImageButton create = new ImageButton(context);
        create.setContentDescription(label("create"));
        create.setImageDrawable(DashboardArtwork.icon(context, "plus", Color.WHITE));
        create.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        create.setBackground(panel(0xff408da3, 22, 0x4099d6e8));
        create.setEnabled(false); // The approved demo shows this control disabled.
        FrameLayout.LayoutParams createPosition = new FrameLayout.LayoutParams(dp(40), dp(40),
                Gravity.END | Gravity.BOTTOM);
        createPosition.setMarginEnd(dp(15));
        createPosition.bottomMargin = dp(7);
        screen.addView(create, createPosition);
        return screen;
    }

    public View customizedHome(View dashboard, View dock, List<ShortcutGroup> groups, Set<String> selectedIds,
                               Map<Integer, Boolean> expansion, int scrollY, IntConsumer rememberY) {
        LinearLayout backdrop = column();
        backdrop.addView(dashboard, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        backdrop.addView(dock, full());
        backdrop.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            backdrop.setRenderEffect(RenderEffect.createBlurEffect(dp(5), dp(5), Shader.TileMode.CLAMP));
        }

        FrameLayout layer = new FrameLayout(context);
        layer.addView(backdrop, new FrameLayout.LayoutParams(MATCH, MATCH));
        View scrim = new View(context);
        scrim.setBackgroundColor(0x4606090e);
        scrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scrim.setOnClickListener(view -> actions.perform(BACK, ""));
        layer.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        View sheet = shortcutSheet(groups, selectedIds, expansion, scrollY, rememberY);
        int available = context.getResources().getConfiguration().screenWidthDp;
        int initialWidth = available > 0 ? dp(Math.min(480, Math.round(available * .82f))) : WRAP;
        FrameLayout.LayoutParams placement = new FrameLayout.LayoutParams(initialWidth, WRAP, Gravity.TOP | Gravity.END);
        placement.setMargins(dp(14), dp(14), dp(14), dp(26));
        layer.addView(sheet, placement);
        View anchor = dashboard.findViewWithTag(CUSTOMIZE);
        layer.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                positionShortcutSheet(layer, sheet, anchor, placement));
        layer.post(() -> positionShortcutSheet(layer, sheet, anchor, placement));
        return layer;
    }

    private void positionShortcutSheet(FrameLayout layer, View sheet, View anchor,
                                       FrameLayout.LayoutParams placement) {
        int width = layer.getWidth();
        int height = layer.getHeight();
        int margin = dp(14);
        if (width <= margin * 2 || height <= margin * 2) {
            return;
        }
        int sheetWidth = Math.min(dp(480), Math.min(width - 2 * margin, Math.round(width * .82f)));
        int top = margin;
        int end = margin;
        if (anchor != null) {
            int[] anchorPosition = new int[2];
            int[] rootPosition = new int[2];
            anchor.getLocationInWindow(anchorPosition);
            layer.getLocationInWindow(rootPosition);
            int anchorLeft = anchorPosition[0] - rootPosition[0];
            int anchorBottom = anchorPosition[1] - rootPosition[1] + anchor.getHeight();
            int maxTop = Math.max(margin, height - dp(244));
            top = Math.max(margin, Math.min(anchorBottom + dp(10), maxTop));
            int endGap = layer.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                    ? anchorLeft : width - anchorLeft - anchor.getWidth();
            end = Math.max(margin, Math.min(endGap, width - sheetWidth - margin));
        }
        if (placement.width != sheetWidth || placement.topMargin != top || placement.getMarginEnd() != end) {
            placement.width = sheetWidth;
            placement.topMargin = top;
            placement.setMarginEnd(end);
            sheet.setLayoutParams(placement);
        }
    }

    private View shortcutSheet(List<ShortcutGroup> groups, Set<String> selectedIds,
                               Map<Integer, Boolean> expansion, int scrollY, IntConsumer rememberY) {
        LinearLayout sheet = column();
        sheet.setClickable(true);
        sheet.setBackground(panel(0xeb191e22, 17, 0x2dabbcc5));
        sheet.setClipToOutline(true);
        sheet.setElevation(dp(14));
        if (Build.VERSION.SDK_INT >= 28) {
            sheet.setAccessibilityPaneTitle(label("quick_access"));
        }
        LinearLayout top = row();
        pad(top, 14, 1, 4, 0);
        top.addView(homeText(label("quick_access"), 14, theme.text, true), weighted());
        View close = iconButton("close", label("close_customizer"), BACK, "");
        close.setBackground(panel(0x17c0c9cf, 17, 0));
        top.addView(close, square(34));
        sheet.addView(top, spaced(6, 3));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = column();
        pad(content, 13, 0, 13, 4);
        content.addView(homeText(label("customize_description"), 11, theme.muted, false), spaced(0, 15));
        for (ShortcutGroup group : groups) {
            if (group.options.isEmpty()) {
                continue;
            }
            LinearLayout options = column();
            pad(options, 0, 1, 0, 1);
            for (Tile tile : group.options) {
                LinearLayout choice = row();
                choice.setMinimumHeight(dp(41));
                choice.setBackground(panel(0x70404951, 11, 0));
                pad(choice, 7, 2, 3, 2);
                ImageView marker = art(tile.artwork, theme.accent);
                marker.setBackground(panel(0xff232c32, 8, 0));
                pad(marker, 5, 5, 5, 5);
                choice.addView(marker, square(28));
                LinearLayout copy = column();
                pad(copy, 7, 0, 3, 0);
                copy.addView(homeText(tile.title, 12, theme.text, true), full());
                if (!tile.subtitle.isEmpty()) {
                    copy.addView(homeText(tile.subtitle, 10, theme.muted, false), spaced(2, 0));
                }
                choice.addView(copy, weighted());
                CheckBox check = new CheckBox(context);
                check.setButtonDrawable((Drawable) null);
                check.setBackground(shortcutMark());
                check.setContentDescription(tile.title);
                check.setChecked(selectedIds.contains(tile.id));
                check.setOnCheckedChangeListener((button, checked) -> actions.perform(CUSTOMIZE_TOGGLE, tile.id));
                choice.addView(check, square(38));
                choice.setOnClickListener(view -> check.toggle());
                options.addView(choice, spaced(2, 2));
            }
            if (!group.title.isEmpty()) {
                LinearLayout title = row();
                title.setMinimumHeight(dp(40));
                title.setBackground(panel(0x34535d64, 11, 0));
                pad(title, 8, 0, 8, 0);
                title.setContentDescription(group.title);
                title.addView(homeText(group.title, 12, theme.text, true), weighted());
                ImageView indicator = icon("down", theme.muted);
                title.addView(indicator, square(14));
                boolean expanded = expansion.getOrDefault(group.id, group.expanded);
                title.setSelected(expanded);
                indicator.setRotation(expanded ? 180f : 0f);
                options.setVisibility(expanded ? View.VISIBLE : View.GONE);
                clickable(title, () -> {
                    boolean open = options.getVisibility() != View.VISIBLE;
                    options.setVisibility(open ? View.VISIBLE : View.GONE);
                    indicator.setRotation(open ? 180f : 0f);
                    title.setSelected(open);
                    expansion.put(group.id, open);
                });
                content.addView(title, spaced(4, 1));
            }
            content.addView(options, spaced(0, group.title.isEmpty() ? 8 : 4));
        }
        scroll.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        rememberScroll(scroll, scrollY, rememberY);
        sheet.addView(scroll, new LinearLayout.LayoutParams(MATCH, WRAP, 1));

        TextView save = homeText(label("save"), 13, Color.WHITE, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(panel(0xff3b8293, 10, 0x408fcedc));
        action(save, CUSTOMIZE_SAVE, "");
        LinearLayout.LayoutParams savePosition = new LinearLayout.LayoutParams(MATCH, dp(36));
        savePosition.setMargins(dp(13), dp(16), dp(13), dp(13));
        sheet.addView(save, savePosition);
        return sheet;
    }

    private Drawable shortcutMark() {
        LayerDrawable on = new LayerDrawable(new Drawable[]{
                panel(0xff408b9c, 3, 0x8099d6e8), context.getDrawable(R.drawable.concept_popup_check)});
        on.setLayerGravity(0, Gravity.CENTER);
        on.setLayerSize(0, dp(15), dp(15));
        on.setLayerGravity(1, Gravity.CENTER);
        on.setLayerSize(1, dp(12), dp(12));
        on.getDrawable(1).mutate().setTint(Color.WHITE);
        LayerDrawable off = new LayerDrawable(new Drawable[]{panel(0xff222a2e, 3, 0xff52626c)});
        off.setLayerGravity(0, Gravity.CENTER);
        off.setLayerSize(0, dp(15), dp(15));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_checked}, on);
        states.addState(new int[]{}, off);
        return states;
    }

    private void rememberScroll(ScrollView scroll, int y, IntConsumer rememberY) {
        scroll.setOnScrollChangeListener((view, x, currentY, oldX, oldY) -> rememberY.accept(currentY));
        if (y != 0) {
            scroll.post(() -> scroll.scrollTo(0, y));
        }
    }

    public View market(List<Tile> categories, String selectedCategory, List<Tile> taskFilters,
                       String selectedTag, String query, boolean mine, List<Entry> entries) {
        return market(categories, selectedCategory, taskFilters, selectedTag, query, mine, entries,
                label("sort_downloads"));
    }

    public View market(List<Tile> categories, String selectedCategory, List<Tile> taskFilters,
                       String selectedTag, String query, boolean mine, List<Entry> entries, String sortLabel) {
        return market(categories, selectedCategory, taskFilters, selectedTag, query, mine, entries,
                sortLabel, "", false);
    }

    public View market(List<Tile> categories, String selectedCategory, List<Tile> taskFilters,
                       String selectedTag, String query, boolean mine, List<Entry> entries,
                       String sortLabel, String officialLabel, boolean officialOnly) {
        return market(categories, selectedCategory, taskFilters, selectedTag, query, mine, entries, entries,
                sortLabel, officialLabel, officialOnly);
    }

    public View market(List<Tile> categories, String selectedCategory, List<Tile> taskFilters,
                       String selectedTag, String query, boolean mine, List<Entry> entries, List<Entry> installedEntries,
                       String sortLabel, String officialLabel, boolean officialOnly) {
        List<Entry> availableEntries = copy(entries);
        List<Entry> installedStrip = copy(installedEntries);
        Page page = new Page(dashboardToolbar(label("market_title"), true, "market"));
        page.root.addView(divider(), 1, new LinearLayout.LayoutParams(MATCH, dp(1)));
        pad(page.body, 15, 14, 15, 19);
        LinearLayout tabs = row();
        tabs.setBackground(panel(0xff191d20, 24, 0));
        pad(tabs, 4, 4, 4, 4);
        for (Tile option : categories) {
            LinearLayout tab = row();
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(dp(44));
            boolean selected = option.id.equals(selectedCategory);
            int color = selected ? theme.accent : theme.muted;
            tab.addView(icon(option.artwork, color), square(15));
            TextView title = homeText(option.title, 11, color, selected);
            pad(title, 5, 0, 0, 0);
            tab.addView(title, wrap());
            if (selected) {
                tab.setBackground(panel(0x19a9d5e8, 18, 0));
            }
            action(tab, CATEGORY, option.id);
            tab.setSelected(selected);
            tabs.addView(tab, weighted());
        }
        page.body.addView(tabs, spaced(1, 11));

        LinearLayout search = row();
        search.setMinimumHeight(dp(38));
        search.setBackground(panel(0xff191d20, 17, theme.line));
        pad(search, 9, 0, 3, 0);
        search.addView(icon("search", theme.muted), square(15));
        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH | (Build.VERSION.SDK_INT >= 26 ? EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING : 0));
        if (Build.VERSION.SDK_INT >= 26) {
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        input.setTextSize(13);
        input.setTypeface(ConceptTypography.weight(displayTypeface, 450));
        input.setIncludeFontPadding(false);
        input.setTextColor(theme.text);
        input.setHintTextColor(theme.muted);
        input.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        input.setHint(label("search_extensions"));
        input.setContentDescription(label("search_extensions"));
        input.setText(query);
        View clear = glyphButton("close", label("clear_search"), view -> input.setText(""));
        clear.setVisibility(query.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        search.addView(input, weighted());
        search.addView(clear, square(38));
        page.body.addView(search, spaced(0, 3));

        HorizontalScrollView filters = horizontal();
        LinearLayout filterRow = row();
        if (!officialLabel.isEmpty()) {
            addChip(filterRow, new Tile("telegram", officialLabel, "", "send"), OFFICIAL, officialOnly);
        }
        for (Tile tile : taskFilters) {
            addChip(filterRow, tile, FILTER, tile.id.equals(selectedTag));
        }
        filters.addView(filterRow, wrap());
        page.body.addView(filters, spaced(0, 6));

        LinearLayout results = column();
        page.body.addView(results, full());
        boolean showHighlights = selectedTag.isEmpty();
        renderResults(results, availableEntries, installedStrip, query, mine, showHighlights, sortLabel);
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                String currentQuery = text.toString();
                clear.setVisibility(currentQuery.isEmpty() ? View.INVISIBLE : View.VISIBLE);
                actions.search(currentQuery);
                renderResults(results, availableEntries, installedStrip, currentQuery, mine, showHighlights, sortLabel);
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
        return page.root;
    }

    private void renderResults(LinearLayout results, List<Entry> entries, List<Entry> installedEntries,
                               String query, boolean mine, boolean showHighlights, String sortLabel) {
        results.removeAllViews();
        if (!mine && showHighlights && query.trim().isEmpty()) {
            LinearLayout installed = row();
            boolean hasInstalled = false;
            for (Entry entry : installedEntries) {
                if (entry.installed) {
                    hasInstalled = true;
                    LinearLayout tile = column();
                    tile.setGravity(Gravity.CENTER);
                    pad(tile, 5, 8, 5, 8);
                    tile.addView(entryArt(entry, 43), square(43));
                    TextView caption = homeText(entry.title, 10, theme.text, true);
                    caption.setMaxLines(2);
                    caption.setGravity(Gravity.CENTER);
                    tile.addView(caption, spaced(4, 0));
                    action(tile, DETAIL, entry.id);
                    installed.addView(tile, new LinearLayout.LayoutParams(dp(68), WRAP));
                }
            }
            if (hasInstalled) {
                LinearLayout showAll = row();
                showAll.setMinimumHeight(dp(34));
                showAll.addView(homeText(label("show_all"), 10, theme.accent, true), wrap());
                showAll.addView(icon("arrow", theme.accent), square(13));
                action(showAll, MINE, "true");
                results.addView(homeHeading(label("my_extensions"), 15, showAll), full());
                HorizontalScrollView strip = horizontal();
                strip.addView(installed, wrap());
                results.addView(strip, spaced(0, 11));
            }
            for (Entry entry : entries) {
                if ("cocoon".equals(entry.id)) {
                    results.addView(cocoonBanner(entry), spaced(2, 12));
                    break;
                }
            }
        }
        String title = mine ? label("my_extensions")
                : query.trim().isEmpty() ? label("catalog") : label("search_results");
        LinearLayout resultHeader = row();
        if (mine) {
            resultHeader.addView(iconButton("back", label("back_to_catalog"), MINE, "false"), square(44));
        }
        resultHeader.addView(homeText(title, 15, theme.text, true), weighted());
        resultHeader.addView(marketSortControl(sortLabel), wrap());
        results.addView(resultHeader, spaced(0, 6));

        LinearLayout list = column();
        boolean any = false;
        for (Entry entry : entries) {
            if (mine && !entry.installed || !matches(entry, query)) {
                continue;
            }
            if (any) {
                list.addView(divider(), new LinearLayout.LayoutParams(MATCH, dp(1)));
            }
            list.addView(entryRow(entry), full());
            any = true;
        }
        if (any) {
            results.addView(list, full());
        } else {
            LinearLayout empty = column();
            pad(empty, 16, 20, 16, 18);
            empty.setBackground(panel(theme.surface, 18, theme.line));
            empty.addView(homeText(label(mine ? "mine_empty" : "search_empty"), 16, theme.text, 650), full());
            empty.addView(homeText(label(mine ? "mine_empty_hint" : "search_empty_hint"), 12, theme.muted, 400),
                    spaced(6, 8));
            View showAll = marketAction(label("show_all"), "", false);
            action(showAll, RESET, "");
            empty.addView(showAll, wrap());
            results.addView(empty, full());
        }
    }

    private View marketSortControl(String sortLabel) {
        LinearLayout control = row();
        control.setMinimumHeight(dp(35));
        control.setContentDescription(formatLabel("market_sort_current", sortLabel));
        pad(control, 7, 4, 7, 4);
        control.addView(icon("sliders", theme.muted), square(16));
        TextView caption = homeText(sortLabel, 10, theme.muted, false);
        pad(caption, 6, 0, 5, 0);
        control.addView(caption, wrap());
        control.addView(icon("down", theme.muted), square(14));
        action(control, SORT, "");
        return control;
    }

    private boolean matches(Entry entry, String query) {
        Locale locale = Build.VERSION.SDK_INT >= 24
                ? context.getResources().getConfiguration().getLocales().get(0) : Locale.getDefault();
        String value = query.trim();
        if (value.startsWith("@")) {
            value = value.substring(1);
        }
        String needle = value.toLowerCase(locale);
        if (entry.title.toLowerCase(locale).contains(needle)) {
            return true;
        }
        for (String term : entry.searchTerms) {
            if (term.toLowerCase(locale).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    public View detail(Entry entry, String actionLabel, boolean favorite) {
        return detail(entry, actionLabel, favorite, null);
    }

    public View detail(Entry entry, String actionLabel, boolean favorite, ReviewSubmission submission) {
        return detail(entry, actionLabel, favorite, submission, null);
    }

    public View detail(Entry entry, String actionLabel, boolean favorite, ReviewSubmission submission,
                       View previewOverride) {
        return detail(entry, actionLabel, favorite, submission, previewOverride, true);
    }

    public View detail(Entry entry, String actionLabel, boolean favorite, ReviewSubmission submission,
                       View previewOverride, boolean actionEnabled) {
        return detail(entry, actionLabel, favorite, submission, previewOverride, actionEnabled, false);
    }

    public View detail(Entry entry, String actionLabel, boolean favorite, ReviewSubmission submission,
                       View previewOverride, boolean actionEnabled, boolean capability) {
        LinearLayout titleBar = row();
        titleBar.setMinimumHeight(dp(51));
        pad(titleBar, 10, 0, 10, 0);
        View back = iconButton("back", label("back"), BACK, "");
        back.setBackground(panel(0x18afbbc3, 19, 0x23afbbc3));
        titleBar.addView(back, square(37));
        TextView title = homeText(label(capability ? "telegram_features" : "market_title"), 15, theme.text, true);
        title.setGravity(Gravity.CENTER);
        titleBar.addView(title, weighted());
        View share = iconButton("share", label("share_extension"), SHARE, entry.id);
        share.setBackground(panel(0x18afbbc3, 19, 0x23afbbc3));
        titleBar.addView(share, square(37));
        Page page = new Page(titleBar);
        page.root.addView(divider(), 1, new LinearLayout.LayoutParams(MATCH, dp(1)));
        pad(page.body, 15, 11, 15, 21);

        LinearLayout identity = row();
        identity.setMinimumHeight(dp(76));
        pad(identity, 12, 10, 11, 10);
        identity.setBackground(tintedPanel(theme.surface, theme.accent, .11f, .9f, 0f, 260, 20));
        identity.addView(entryArt(entry, 54), square(54));
        LinearLayout copy = column();
        pad(copy, 9, 0, 6, 0);
        copy.addView(homeText(entry.title, 19, theme.text, 720), full());
        copy.addView(homeText(entry.tagline, 11, theme.muted, false), spaced(4, 0));
        copy.addView(homeText(entry.developer, 10, theme.muted, false), spaced(3, 0));
        identity.addView(copy, weighted());
        if (actionLabel != null && !actionLabel.isEmpty()) {
            TextView action = homeText(actionLabel, 11, Color.WHITE, 650);
            action.setGravity(Gravity.CENTER);
            action.setMinimumHeight(dp(32));
            pad(action, 12, 4, 12, 4);
            action.setBackground(panel(mix(theme.surface, theme.accent, .39f), 18,
                    translucent(theme.accent, .22f)));
            action(action, ENTRY_ACTION, entry.id);
            action.setEnabled(actionEnabled);
            if (!actionEnabled) {
                action.setAlpha(.42f);
            }
            identity.addView(action, wrap());
        }
        page.body.addView(identity, spaced(3, 12));
        if (!entry.metrics.isEmpty()) {
            LinearLayout facts = row();
            facts.setMinimumHeight(dp(48));
            facts.setBaselineAligned(false);
            facts.setBackground(panel(0xff191e21, 13, 0));
            List<Line> summary = new ArrayList<>(entry.metrics);
            boolean standardFacts = summary.size() == 2;
            if (standardFacts) {
                Line score = summary.get(0);
                String caption = entry.ratingCountLabel.isEmpty()
                        ? score.label : formatLabel("ratings_count", entry.ratingCountLabel);
                summary.set(0, new Line(caption, score.value));
                summary.add(new Line(entry.developer, label("kind_" + entry.kind)));
            }
            for (int index = 0; index < summary.size(); index++) {
                if (index > 0) {
                    View rule = new View(context);
                    rule.setBackgroundColor(theme.line);
                    facts.addView(rule, new LinearLayout.LayoutParams(dp(1), dp(24)));
                }
                Line fact = summary.get(index);
                LinearLayout cell = column();
                pad(cell, 4, 6, 4, 6);
                LinearLayout value = row();
                value.setGravity(Gravity.CENTER);
                if (standardFacts && index < 2) {
                    int ink = index == 0 ? 0xffe8bd61 : theme.muted;
                    LinearLayout.LayoutParams glyph = square(12);
                    glyph.setMarginEnd(dp(4));
                    value.addView(icon(index == 0 ? "star" : "download", ink), glyph);
                }
                value.addView(homeText(fact.value, 12, theme.text, 650), wrap());
                cell.addView(value, full());
                TextView caption = homeText(fact.label, 9, theme.muted, false);
                caption.setGravity(Gravity.CENTER);
                caption.setSingleLine(true);
                caption.setEllipsize(TextUtils.TruncateAt.END);
                cell.addView(caption, spaced(4, 0));
                facts.addView(cell, weighted());
            }
            page.body.addView(facts, spaced(0, 13));
        }
        if (previewOverride != null) {
            page.body.addView(previewOverride, spaced(4, 16));
        } else if (!entry.previews.isEmpty()) {
            page.body.addView(previewGallery(entry), spaced(4, 16));
        }
        page.body.addView(divider(), new LinearLayout.LayoutParams(MATCH, dp(1)));
        page.body.addView(homeHeading(label("description"), 15, null), spaced(13, 6));
        page.body.addView(homeText(entry.description, 12, theme.muted, false), spaced(1, 11));
        String[] capabilityGlyphs = {"sparkle", "lock", "layers", "check"};
        for (int index = 0; index < entry.features.size(); index++) {
            LinearLayout feature = labeledGlyph(capabilityGlyphs[index % capabilityGlyphs.length],
                    entry.features.get(index), 11, theme.accent, theme.text);
            feature.setMinimumHeight(dp(32));
            pad(feature, 2, 5, 2, 5);
            page.body.addView(feature, spaced(2, 0));
        }
        addReviews(page.body, entry, submission);
        return page.root;
    }

    private View previewGallery(Entry entry) {
        HorizontalScrollView gallery = horizontal();
        LinearLayout cards = row();
        cards.setGravity(Gravity.TOP);
        for (Preview preview : entry.previews) {
            LinearLayout card = column();
            pad(card, 9, 10, 9, 10);
            GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TR_BL,
                    new int[] {mix(theme.raised, preview.tint, .24f), theme.raised});
            background.setCornerRadius(dp(22));
            background.setStroke(dp(1), theme.line);
            card.setBackground(background);
            card.addView(homeText(preview.task, 15, theme.text, true), full());

            LinearLayout example = column();
            pad(example, 10, 12, 10, 12);
            example.setBackground(panel(theme.surface, 16, theme.line));
            LinearLayout title = row();
            title.addView(entryArt(entry, 27), square(27));
            TextView name = homeText(entry.title, 12, theme.text, 650);
            pad(name, 7, 0, 0, 0);
            title.addView(name, weighted());
            example.addView(title, full());

            TextView question = homeText(preview.task, 12, theme.text, 450);
            pad(question, 9, 7, 9, 7);
            question.setBackground(panel(theme.selected, 12, 0));
            LinearLayout.LayoutParams bubble = spaced(9, 9);
            bubble.setMarginStart(dp(18));
            example.addView(question, bubble);

            LinearLayout reply = row();
            pad(reply, 8, 7, 8, 7);
            reply.setBackground(panel(theme.surface, 12, theme.line));
            reply.addView(icon("check", theme.accent), square(16));
            TextView response = homeText(preview.answer, 12, theme.text, 400);
            pad(response, 5, 0, 0, 0);
            reply.addView(response, weighted());
            example.addView(reply, full());
            if (!TextUtils.isEmpty(preview.suggestedAction)) {
                TextView suggestion = homeText(preview.suggestedAction, 11, theme.accent, 550);
                suggestion.setGravity(Gravity.CENTER);
                pad(suggestion, 5, 7, 5, 7);
                suggestion.setBackground(panel(theme.selected, 9, 0));
                example.addView(suggestion, spaced(9, 0));
            }
            card.addView(example, spaced(12, 0));
            galleryCard(cards, card, 250, .46f);
        }
        gallery.addView(cards, wrap());
        return gallery;
    }

    private void addReviews(LinearLayout body, Entry entry, ReviewSubmission submission) {
        if (entry.ratingLabel.isEmpty() && entry.reviews.isEmpty() && submission == null) {
            return;
        }
        View writeReview = null;
        if (submission != null) {
            View button = marketAction(label("write_review"), "edit", false);
            clickable(button, () -> reviewDialog(entry, submission));
            writeReview = button;
        }
        LinearLayout.LayoutParams reviewRule = new LinearLayout.LayoutParams(MATCH, dp(1));
        reviewRule.topMargin = dp(16);
        body.addView(divider(), reviewRule);
        body.addView(homeHeading(label("ratings_and_reviews"), 16, writeReview), spaced(10, 8));
        if (!entry.ratingLabel.isEmpty()) {
            LinearLayout summary = row();
            pad(summary, 10, 10, 10, 10);
            summary.setBackground(marketGlass(15));
            TextView score = homeText(entry.ratingLabel, 28, theme.text, 750);
            pad(score, 0, 0, 10, 0);
            summary.addView(score, wrap());
            LinearLayout rating = column();
            TextView stars = homeText("★★★★★", 13, 0xffe8bd61, 650);
            stars.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            rating.addView(stars, full());
            rating.addView(homeText(formatLabel("ratings_count", entry.ratingCountLabel), 10,
                    theme.muted, 400), spaced(4, 0));
            summary.addView(rating, weighted());
            summary.addView(reviewBars(), wrap());
            body.addView(summary, full());
        }
        if (entry.reviews.isEmpty()) {
            return;
        }
        HorizontalScrollView gallery = horizontal();
        LinearLayout cards = row();
        cards.setGravity(Gravity.TOP);
        for (Review review : entry.reviews) {
            LinearLayout card = column();
            pad(card, 12, 11, 12, 11);
            card.setBackground(marketGlass(15));
            LinearLayout title = row();
            title.setGravity(Gravity.TOP);
            String name = TextUtils.isEmpty(review.title) ? label("your_review") : review.title;
            title.addView(homeText(name, 13, theme.text, 650), weighted());
            String date = TextUtils.isEmpty(review.dateLabel) ? label("review_today") : review.dateLabel;
            TextView dateView = homeText(date, 10, theme.muted, 400);
            pad(dateView, 8, 0, 0, 0);
            title.addView(dateView, wrap());
            card.addView(title, full());

            String starText = "★★★★★".substring(0, review.rating) + "☆☆☆☆☆".substring(review.rating);
            TextView stars = homeText(starText, 12, 0xffe8bd61, 650);
            stars.setContentDescription(formatLabel("review_rating", review.rating));
            card.addView(stars, spaced(4, 0));
            card.addView(homeText(review.text, 12, theme.text, 400), spaced(6, 0));
            galleryCard(cards, card, 300, .82f);
        }
        gallery.addView(cards, wrap());
        body.addView(gallery, spaced(8, 0));
    }

    private void galleryCard(LinearLayout gallery, View card, int maximumWidth, float widthFraction) {
        int displayWidth = context.getResources().getConfiguration().screenWidthDp;
        int width = displayWidth > 0 ? Math.min(maximumWidth, Math.round(displayWidth * widthFraction))
                : maximumWidth;
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(width), WRAP);
        size.setMarginEnd(dp(12));
        gallery.addView(card, size);
    }

    private void reviewDialog(Entry entry, ReviewSubmission submission) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout form = column();
        pad(form, 16, 12, 16, 15);
        form.setFocusableInTouchMode(true);

        LinearLayout header = row();
        TextView heading = homeText(formatLabel("review_for", entry.title), 17, theme.text, 700);
        header.addView(heading, weighted());
        header.addView(glyphButton("close", label("close_customizer"), view -> dialog.dismiss()), square(44));
        form.addView(header, full());

        form.addView(homeText(label("your_rating"), 12, theme.muted, 450), spaced(8, 8));
        LinearLayout stars = row();
        TextView[] choices = new TextView[5];
        for (int index = 0; index < choices.length; index++) {
            int score = index + 1;
            TextView option = homeText(Integer.toString(score), 13, theme.muted, 450);
            option.setMinHeight(dp(44));
            option.setGravity(Gravity.CENTER);
            option.setContentDescription(formatLabel("review_rating", score));
            Drawable mark = DashboardArtwork.icon(context, "star", theme.muted);
            mark.setBounds(0, 0, dp(15), dp(15));
            option.setCompoundDrawablesRelative(null, null, mark, null);
            option.setCompoundDrawablePadding(dp(3));
            pad(option, 7, 0, 7, 0);
            option.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(android.widget.RadioButton.class.getName());
                    info.setCheckable(true);
                    info.setChecked(host.isSelected());
                }
            });
            clickable(option, () -> selectReviewRating(choices, score));
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, WRAP, 1);
            if (index > 0) {
                position.setMarginStart(dp(6));
            }
            stars.addView(option, position);
            choices[index] = option;
        }
        selectReviewRating(choices, choices.length);
        form.addView(stars, full());

        EditText title = addReviewField(form, "review_title", "review_title_hint", 80, false);
        EditText review = addReviewField(form, "review_text", "review_text_hint", 1500, true);
        View save = marketAction(label("save_review"), "check", true);
        clickable(save, () -> {
            String body = review.getText().toString().trim();
            if (body.isEmpty()) {
                review.setError(label("review_required"));
                review.requestFocus();
                return;
            }
            int rating = choices.length;
            for (int index = 0; index < choices.length; index++) {
                if (choices[index].isSelected()) {
                    rating = index + 1;
                    break;
                }
            }
            String headline = title.getText().toString().trim();
            dialog.dismiss();
            submission.submit(entry.id, headline, body, rating);
        });
        form.addView(save, spaced(16, 0));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(marketGlass(21));
        scroll.setClipToOutline(true);
        scroll.addView(form, new ScrollView.LayoutParams(MATCH, WRAP));
        dialog.setContentView(scroll);
        form.requestFocus();
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        dialog.show();
        int width = Math.min(360, context.getResources().getConfiguration().screenWidthDp - 32);
        window.setLayout(dp(width), WRAP);
    }

    private void selectReviewRating(TextView[] choices, int score) {
        for (int index = 0; index < choices.length; index++) {
            TextView option = choices[index];
            boolean selected = index + 1 == score;
            int tint = selected ? theme.accent : theme.muted;
            option.setSelected(selected);
            option.setTextColor(tint);
            option.setCompoundDrawableTintList(ColorStateList.valueOf(tint));
            option.setBackground(panel(selected ? theme.selected : theme.raised, 12,
                    selected ? (theme.accent & 0x00ffffff) | 0x60000000 : theme.line));
        }
    }

    private EditText addReviewField(LinearLayout form, String key, String hint, int maxLength, boolean multiline) {
        TextView label = homeText(label(key), 12, theme.muted, 450);
        EditText field = new EditText(context);
        field.setId(View.generateViewId());
        label.setLabelFor(field.getId());
        form.addView(label, spaced(13, 6));
        field.setHint(label(hint));
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxLength)});
        field.setTextSize(14);
        field.setTextColor(theme.text);
        field.setHintTextColor(theme.muted);
        field.setMinHeight(dp(44));
        field.setBackground(panel(theme.raised, 12, theme.line));
        pad(field, 11, 9, 11, 9);
        if (Build.VERSION.SDK_INT >= 26) {
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        field.setImeOptions((Build.VERSION.SDK_INT >= 26 ? EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING : 0));
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | (multiline ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        field.setTypeface(ConceptTypography.weight(displayTypeface, 450));
        field.setIncludeFontPadding(false);
        if (multiline) {
            field.setGravity(Gravity.TOP | Gravity.START);
            field.setMinLines(4);
            field.setMaxLines(6);
        } else {
            field.setMaxLines(1);
        }
        form.addView(field, full());
        return field;
    }

    private String formatLabel(String key, Object... arguments) {
        android.content.res.Configuration configuration = context.getResources().getConfiguration();
        Locale locale = Build.VERSION.SDK_INT >= 24 ? configuration.getLocales().get(0) : configuration.locale;
        return String.format(locale, label(key), arguments);
    }

    /** Localized model setup copy. Session decisions and the offer come from the host. */
    public static final class ConnectionPresentation {
        private final String intro;
        private final String title;
        private final String subtitle;
        private final String price;
        private final String period;
        private final String status;
        private final String note;

        public ConnectionPresentation(String intro, String title, String subtitle, String price, String period,
                                      String status, String note) {
            this.intro = intro;
            this.title = title;
            this.subtitle = subtitle;
            this.price = price;
            this.period = period;
            this.status = status;
            this.note = note;
        }
    }

    public View connection(Entry entry, List<Tile> modes, String selectedMode, List<Line> details,
                           String actionLabel) {
        return connection(entry, modes, selectedMode, details, "", "", actionLabel, false);
    }

    public View connection(Entry entry, List<Tile> modes, String selectedMode, List<Line> details,
                           String planTitle, String planCaption, String actionLabel, boolean connected) {
        return connection(entry, modes, selectedMode, details, new ConnectionPresentation(
                label("connection_description"), planTitle, "", "", "", "", planCaption),
                actionLabel, connected, false);
    }

    public View connection(Entry entry, List<Tile> modes, String selectedMode, List<Line> details,
                           ConnectionPresentation wording, String actionLabel, boolean connected, boolean ready) {
        Page page = new Page(personHeader(entry, label("model_and_payment"), false));
        pad(page.body, 15, 14, 15, 24);
        TextView heading = homeText(label(connected ? "model_settings" : "connect_model"), 20, theme.text, 720);
        heading.setLetterSpacing(-.025f);
        if (Build.VERSION.SDK_INT >= 28) {
            heading.setAccessibilityHeading(true);
        }
        page.body.addView(heading, spaced(2, 0));
        page.body.addView(homeText(wording.intro, 12, theme.muted, 400), spaced(6, 13));

        LinearLayout options = row();
        options.setBaselineAligned(false);
        for (int index = 0; index < modes.size(); index++) {
            Tile mode = modes.get(index);
            LinearLayout option = column();
            boolean selected = mode.id.equals(selectedMode);
            int border = selected ? translucent(theme.accent, .47f) : 0;
            option.setBackground(panel(selected ? mix(theme.surface, theme.accent, .13f) : theme.surface, 14, border));
            pad(option, 10, 10, 10, 10);
            option.addView(icon(mode.artwork, theme.accent), square(18));
            option.addView(homeText(mode.title, 12, theme.text, 650), spaced(6, 0));
            option.addView(homeText(mode.subtitle, 10, theme.muted, 400), spaced(4, 0));
            option.setSelected(selected);
            action(option, MODE, mode.id);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, MATCH, 1f);
            if (index > 0) {
                size.setMarginStart(dp(7));
            }
            options.addView(option, size);
        }
        page.body.addView(options, spaced(0, 13));

        LinearLayout plan = column();
        pad(plan, 13, 12, 13, 12);
        plan.setBackground(marketGlass(17));
        boolean offer = !wording.price.isEmpty();
        if (!wording.title.isEmpty()) {
            LinearLayout planHeading = row();
            LinearLayout title = column();
            title.addView(homeText(wording.title, 16, theme.text, 650), full());
            if (!wording.subtitle.isEmpty()) {
                title.addView(homeText(wording.subtitle, 10, theme.muted, 400), spaced(4, 0));
            }
            planHeading.addView(title, weighted());
            if (offer) {
                LinearLayout price = column();
                price.setGravity(Gravity.END);
                LinearLayout badge = row();
                badge.addView(homeText(wording.price, 19, theme.text, 650), wrap());
                LinearLayout.LayoutParams symbol = square(16);
                symbol.setMarginStart(dp(4));
                badge.addView(icon("star", 0xffe5c37c), symbol);
                price.addView(badge, wrap());
                price.addView(homeText(wording.period, 10, theme.muted, 400), spaced(4, 0));
                LinearLayout.LayoutParams priceSize = wrap();
                priceSize.setMarginStart(dp(10));
                planHeading.addView(price, priceSize);
            }
            plan.addView(planHeading, spaced(0, 7));
        }
        String[] offerGlyphs = {"chat", "sparkle", "lock"};
        for (int index = 0; index < details.size(); index++) {
            Line line = details.get(index);
            if (offer) {
                plan.addView(labeledGlyph(offerGlyphs[index % offerGlyphs.length], line.label, 11,
                        theme.accent, theme.text), spaced(7, 0));
            } else {
                LinearLayout fact = row();
                TextView title = homeText(line.label, 11, theme.muted, 400);
                pad(title, 0, 0, 8, 0);
                fact.addView(title, weighted());
                TextView value = homeText(line.value, 11, theme.text, 520);
                value.setMaxWidth(dp(160));
                value.setGravity(Gravity.END);
                fact.addView(value, wrap());
                if ("own".equals(selectedMode) && index == 2) {
                    LinearLayout.LayoutParams symbol = square(13);
                    symbol.setMarginStart(dp(5));
                    fact.addView(icon("lock", theme.muted), symbol);
                }
                plan.addView(fact, spaced(8, 0));
            }
        }
        if (!wording.status.isEmpty()) {
            plan.addView(labeledGlyph("check", wording.status, 11, theme.accent, theme.accent), spaced(10, 0));
        }
        if (!wording.note.isEmpty()) {
            plan.addView(homeText(wording.note, 10, theme.muted, 400), spaced(9, 0));
        }
        if (actionLabel != null && !actionLabel.isEmpty()) {
            View connect = marketAction(actionLabel, ready ? "chat" : "", true);
            action(connect, CONNECT, selectedMode);
            plan.addView(connect, spaced(10, 0));
        }
        page.body.addView(plan, full());
        if (connected) {
            View disconnect = marketAction(label("disconnect_model"), "", false);
            action(disconnect, DISCONNECT, entry.id);
            page.body.addView(disconnect, spaced(7, 0));
        }
        return page.root;
    }

    public View conversation(Entry entry, String status, List<Tile> prompts, List<Message> messages) {
        return conversation(entry, label("assistant"), status, prompts, messages, false);
    }

    public View conversation(Entry entry, String subtitle, String status, List<Tile> prompts,
                             List<Message> messages, boolean modelControls) {
        return conversation(entry, subtitle, status, prompts, messages, modelControls, true, "");
    }

    public View conversation(Entry entry, String subtitle, String status, List<Tile> prompts,
                             List<Message> messages, boolean modelControls, boolean withMenu,
                             String knowledgeNotice) {
        return conversation(entry, subtitle, status, prompts, messages, modelControls, withMenu,
                knowledgeNotice, ChatAppearance.Palette.SAND);
    }

    public View conversation(Entry entry, String subtitle, String status, List<Tile> prompts,
                             List<Message> messages, boolean modelControls, boolean withMenu,
                             String knowledgeNotice, ChatAppearance.Palette palette) {
        Page page = new Page(personHeader(entry, subtitle, withMenu));
        page.root.setBackground(ChatAppearance.wallpaper(context, palette));
        if (modelControls) {
            HorizontalScrollView controls = horizontal();
            LinearLayout buttons = row();
            buttons.addView(textButton(label("model_and_payment"), label("model_and_payment"),
                    MODEL_SETTINGS, entry.id, false), wrap());
            buttons.addView(textButton(label("other_assistant"), label("other_assistant"),
                    ASSISTANT_CHOOSER, entry.id, false), wrap());
            controls.addView(buttons, wrap());
            page.body.addView(controls, spaced(0, 8));
        }
        TextView notice = text(status, 13, theme.muted, false);
        notice.setGravity(Gravity.CENTER);
        page.body.addView(notice, spaced(8, 12));
        LinearLayout welcome = column();
        welcome.setGravity(Gravity.CENTER_HORIZONTAL);
        pad(welcome, 16, 16, 16, 13);
        welcome.setBackground(panel(0xe6191c1f, 22, 0x10e8ecee));
        welcome.addView(entryArt(entry, 62), square(62));
        TextView welcomeTitle = text(label("assistant_welcome"), 21, theme.text, true);
        welcomeTitle.setGravity(Gravity.CENTER);
        welcome.addView(welcomeTitle, spaced(10, 4));
        TextView welcomeDescription = text(entry.tagline, 14, theme.muted, false);
        welcomeDescription.setGravity(Gravity.CENTER);
        welcome.addView(welcomeDescription, spaced(0, 8));
        for (Tile prompt : prompts) {
            LinearLayout item = row();
            item.setBackground(panel(theme.raised, 13, theme.line));
            item.setMinimumHeight(dp(46));
            pad(item, 10, 5, 10, 5);
            item.addView(icon("chat", theme.accent), square(19));
            TextView text = text(prompt.title, 14, theme.text, false);
            pad(text, 8, 0, 0, 0);
            item.addView(text, weighted());
            action(item, PROMPT, prompt.id);
            welcome.addView(item, spaced(6, 0));
        }
        if (!knowledgeNotice.isEmpty()) {
            TextView knowledge = text(knowledgeNotice, 12, theme.muted, false);
            knowledge.setGravity(Gravity.CENTER);
            welcome.addView(knowledge, spaced(9, 0));
        }
        page.body.addView(welcome, full());
        for (Message message : messages) {
            LinearLayout bubble = column();
            pad(bubble, 12, 9, 12, 7);
            bubble.setBackground(ChatAppearance.bubble(context, palette, message.own));
            TextView messageText = text(message.text, 15, theme.text, false);
            int width = context.getResources().getConfiguration().screenWidthDp;
            messageText.setMaxWidth(dp(Math.min(450, width > 0 ? (int) (width * .73f) : 265)));
            bubble.addView(messageText, wrap());
            for (Tile link : message.links) {
                View action = textButton(link.title, link.title, CONVERSATION_LINK, link.id, false);
                bubble.addView(action, spaced(3, 0));
            }
            if (!message.time.isEmpty()) {
                TextView time = text(message.time, 11, theme.muted, false);
                time.setGravity(Gravity.END);
                bubble.addView(time, spaced(3, 0));
            }
            LinearLayout.LayoutParams bubbleSize = new LinearLayout.LayoutParams(WRAP, WRAP);
            bubbleSize.gravity = message.own ? Gravity.END : Gravity.START;
            bubbleSize.topMargin = dp(8);
            page.body.addView(bubble, bubbleSize);
        }

        LinearLayout composer = row();
        pad(composer, 14, 0, 11, 0);
        composer.setMinimumHeight(dp(51));
        composer.setBackground(ChatAppearance.composer(context));
        TextView hint = text(label("assistant_message"), 15, theme.muted, false);
        composer.addView(hint, weighted());
        composer.addView(icon("send", theme.muted), square(21));
        LinearLayout.LayoutParams composerSize = full();
        composerSize.setMargins(dp(12), dp(4), dp(12), dp(8));
        page.root.addView(composer, composerSize);
        if (!messages.isEmpty()) {
            page.body.post(() -> page.scroll.fullScroll(View.FOCUS_DOWN));
        }
        return page.root;
    }

    private void addFeatureGrid(LinearLayout body, List<Tile> features) {
        int columns = context.getResources().getConfiguration().screenWidthDp >= 700 ? 3 : 2;
        for (int start = 0; start < features.size(); start += columns) {
            LinearLayout gridRow = row();
            gridRow.setBaselineAligned(false);
            for (int offset = 0; offset < columns; offset++) {
                int index = start + offset;
                LinearLayout.LayoutParams cellSize = new LinearLayout.LayoutParams(0, MATCH, 1);
                if (offset != columns - 1) {
                    cellSize.setMarginEnd(dp(7));
                }
                if (index >= features.size()) {
                    gridRow.addView(new View(context), cellSize);
                    continue;
                }
                Tile feature = features.get(index);
                LinearLayout cell = row();
                pad(cell, 11, 9, 8, 9);
                cell.setMinimumHeight(dp(75));
                Capability capability = Capability.of(feature.id);
                cell.setBackground(tintedPanel(theme.surface, capability.tint, .20f,
                        1f, 1f, 132, 12));
                ImageView badge = art(feature.artwork, Color.WHITE);
                GradientDrawable symbol = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{capability.light, capability.dark});
                symbol.setCornerRadius(dp(9));
                badge.setBackground(symbol);
                pad(badge, 7, 7, 7, 7);
                cell.addView(badge, square(39));
                LinearLayout details = column();
                pad(details, 9, 0, 0, 0);
                details.addView(homeText(feature.title, 14, theme.text, true), full());
                details.addView(homeText(feature.subtitle, 11, theme.muted, false), spaced(4, 0));
                if (feature.canConnect) {
                    details.addView(homeText(label("connect_service"), 10, theme.accent, true), spaced(5, 0));
                }
                cell.addView(details, weighted());
                action(cell, FEATURE, feature.id);
                gridRow.addView(cell, cellSize);
            }
            body.addView(gridRow, spaced(0, start + columns < features.size() ? 9 : 0));
        }
    }

    private enum Capability {
        PREMIUM(0xff8972d7, 0xffa567f3, 0xff6434d6),
        STARS(0xffc49358, 0xffffc347, 0xffeaa026),
        GIFTS(0xffb16b8c, 0xffe674a4, 0xffc7477a),
        WALLET(0xff5b9bc5, 0xff00cbea, 0xff0096d0),
        FRAGMENT(0xff5b9bc5, 0xff8dcdf1, 0xff4eaaec),
        COCOON(0xff8972d7, 0xff9e70e5, 0xff6240a8);

        final int tint;
        final int light;
        final int dark;

        Capability(int tint, int light, int dark) {
            this.tint = tint;
            this.light = light;
            this.dark = dark;
        }

        static Capability of(String id) {
            for (Capability value : values()) {
                if (value.name().equalsIgnoreCase(id)) {
                    return value;
                }
            }
            return PREMIUM;
        }
    }

    private View banner() {
        LinearLayout banner = row();
        pad(banner, 17, 12, 15, 3);
        banner.setGravity(Gravity.TOP);
        banner.setMinimumHeight(dp(122));
        banner.setBackground(tintedPanel(mix(theme.surface, 0xff655088, .08f), 0xff8570d8,
                .26f, .70f, 1.15f, 171, 14));
        LinearLayout copy = column();
        pad(copy, 0, 7, 0, 6);
        copy.addView(homeText(label("market_banner_title"), 19, theme.text, true), full());
        copy.addView(homeText(label("market_banner_subtitle"), 12, theme.muted, false), spaced(7, 0));
        banner.addView(copy, weighted());
        int available = context.getResources().getConfiguration().screenWidthDp;
        int size = available > 0 && available < 360 ? 106 : 127;
        LinearLayout.LayoutParams imageSize = new LinearLayout.LayoutParams(dp(size), dp(size * 4 / 5));
        imageSize.gravity = Gravity.BOTTOM;
        banner.addView(art("market_banner", theme.accent), imageSize);
        action(banner, MARKET, "");
        return banner;
    }

    private void addStrip(LinearLayout parent, List<Tile> tiles, String event, boolean cards) {
        HorizontalScrollView strip = horizontal();
        LinearLayout contents = row();
        if (cards) {
            for (Tile tile : tiles) {
                LinearLayout here = column();
                here.setGravity(Gravity.CENTER);
                here.setMinimumHeight(dp(76));
                pad(here, 5, 5, 5, 5);
                int tint = "updates".equals(tile.id) ? 0xffc27b9f : 0xff649dcd;
                if ("spaces".equals(tile.id) || tile.id.startsWith("space:") || "assistant".equals(tile.id)) {
                    tint = 0xff8972d7;
                }
                here.setBackground(tintedPanel(mix(theme.surface, 0xff655088, .08f), tint, .15f,
                        0f, 0f, 83, 15));
                FrameLayout mark = new FrameLayout(context);
                Drawable picture = artwork.drawable(tile.artwork);
                ImageView glyph = picture == null ? icon(tile.artwork, theme.accent) : image(picture);
                int glyphSize = picture == null ? 20 : 29;
                if (picture != null) {
                    glyph.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    glyph.setBackground(panel(Color.BLACK, 16, 0));
                    glyph.setClipToOutline(true);
                }
                mark.addView(glyph, new FrameLayout.LayoutParams(dp(glyphSize), dp(glyphSize), Gravity.CENTER));
                if (tile.unread > 0) {
                    TextView badge = homeText(tile.unread > 99 ? "99+" : Integer.toString(tile.unread),
                            8, Color.WHITE, true);
                    badge.setGravity(Gravity.CENTER);
                    badge.setMinimumWidth(dp(14));
                    pad(badge, 3, 0, 3, 0);
                    badge.setBackground(panel(0xff377d91, 9, theme.surface));
                    badge.setContentDescription(label("unread_items") + " " + tile.unread);
                    mark.addView(badge, new FrameLayout.LayoutParams(WRAP, dp(14), Gravity.TOP | Gravity.END));
                }
                here.addView(mark, new LinearLayout.LayoutParams(dp(38), dp(32)));
                TextView title = homeText(tile.title, 11, theme.text, true);
                title.setGravity(Gravity.CENTER);
                title.setMaxLines(2);
                title.setEllipsize(TextUtils.TruncateAt.END);
                here.addView(title, spaced(4, 0));
                action(here, event, tile.id);
                int cardWidth = dp(79);
                for (String word : tile.title.split("\\s+")) {
                    int wordWidth = (int) Math.ceil(title.getPaint().measureText(word));
                    cardWidth = Math.max(cardWidth, Math.min(dp(120), wordWidth + dp(12)));
                }
                LinearLayout.LayoutParams cardSize = new LinearLayout.LayoutParams(cardWidth, MATCH);
                cardSize.setMarginEnd(dp(8));
                contents.addView(here, cardSize);
            }
        } else {
            for (Tile tile : tiles) {
                LinearLayout chip = row();
                chip.setMinimumHeight(dp(38));
                pad(chip, 10, 0, 10, 0);
                chip.setBackground(panel(theme.surface, 10, 0x1ae0ebf0));
                chip.addView(icon(tile.artwork, theme.muted), square(20));
                TextView title = homeText(tile.title, 12, theme.text, false);
                title.setSingleLine();
                pad(title, 5, 0, 0, 0);
                chip.addView(title, wrap());
                action(chip, event, tile.id);
                LinearLayout.LayoutParams size = wrap();
                size.setMarginEnd(dp(6));
                contents.addView(chip, size);
            }
        }
        strip.addView(contents, wrap());
        parent.addView(strip, spaced(cards ? 1 : 0, 0));
    }

    private void addChip(LinearLayout contents, Tile tile, String event, boolean selected) {
        LinearLayout chip = row();
        chip.setMinimumHeight(dp(34));
        pad(chip, 7, 0, 7, 0);
        if (selected) {
            chip.setBackground(panel(0x1c95d5e5, 13, 0));
        }
        int color = selected ? theme.accent : theme.muted;
        chip.addView(art(tile.artwork.isEmpty() ? "grid" : tile.artwork, color), square(12));
        TextView title = homeText(tile.title, 10, color, false);
        title.setSingleLine(true);
        pad(title, 4, 0, 0, 0);
        chip.addView(title, wrap());
        chip.setSelected(selected);
        action(chip, event, tile.id);
        contents.addView(chip, wrap());
    }

    private View entryRow(Entry entry) {
        LinearLayout product = row();
        pad(product, 0, 6, 3, 6);
        product.setMinimumHeight(dp(66));
        product.addView(entryArt(entry, 48), square(48));
        LinearLayout copy = column();
        pad(copy, 9, 0, 5, 0);
        LinearLayout name = row();
        name.addView(homeText(entry.title, 14, theme.text, true), wrap());
        if (entry.official) {
            ImageView verified = icon("verified", theme.accent);
            verified.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            verified.setContentDescription(label("official_telegram"));
            LinearLayout.LayoutParams verifiedSize = square(13);
            verifiedSize.setMarginStart(dp(4));
            name.addView(verified, verifiedSize);
        }
        copy.addView(name, full());
        copy.addView(homeText(entry.tagline, 11, theme.muted, false), spaced(3, 0));
        LinearLayout info = row();
        TextView developer = homeText(entry.developer, 10, theme.muted, false);
        developer.setSingleLine(true);
        developer.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(developer, wrap());
        if (entry.metrics.size() >= 2) {
            info.addView(catalogMetric("star", entry.metrics.get(0).value, 0xffdfbc73), wrap());
            info.addView(catalogMetric("download", entry.metrics.get(1).value, theme.muted), wrap());
        }
        copy.addView(info, spaced(4, 0));
        product.addView(copy, weighted());
        if (entry.installed) {
            ImageView marker = icon("check", theme.accent);
            marker.setBackground(panel(0x1f99d6e8, 11, 0));
            pad(marker, 4, 4, 4, 4);
            marker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            marker.setContentDescription(label("installed"));
            product.addView(marker, square(21));
        } else {
            product.addView(icon("arrow", theme.muted), square(15));
        }
        action(product, DETAIL, entry.id);
        return product;
    }

    private LinearLayout dashboardToolbar(String subtitle, boolean goBack, String menu) {
        LinearLayout toolbar = row();
        toolbar.setMinimumHeight(dp(52));
        pad(toolbar, goBack ? 8 : 15, 0, 13, 0);
        if (goBack) {
            toolbar.addView(iconButton("back", label("back"), BACK, ""), square(37));
        }
        toolbar.addView(image(context.getDrawable(R.drawable.dashboard_telegram_mark)), square(19));
        LinearLayout titles = column();
        pad(titles, 6, 0, 0, 0);
        titles.addView(homeText("Telegram", 17, theme.text, true), full());
        titles.addView(homeText(subtitle, 9, theme.muted, false), spaced(2, 0));
        toolbar.addView(titles, weighted());
        View accessory = actions.headerAccessory(context);
        if (accessory != null) {
            toolbar.addView(accessory, wrap());
        }
        toolbar.addView(iconButton("more", label(goBack ? "market_menu" : "home_menu"), MENU, menu), square(40));
        return toolbar;
    }

    private View cocoonBanner(Entry entry) {
        LinearLayout banner = row();
        pad(banner, 15, 11, 10, 11);
        banner.setMinimumHeight(dp(130));
        banner.setBackground(tintedPanel(0xff1a1e21, 0xff7758bb, .39f, 1f, .1f, 185, 15));
        LinearLayout copy = column();
        copy.addView(homeText(entry.title, 10, theme.muted, true), full());
        copy.addView(homeText(label("market_cocoon_title"), 18, theme.text, true), spaced(5, 0));
        copy.addView(homeText(label("market_cocoon_blurb"), 11, theme.muted, false), spaced(5, 0));
        LinearLayout link = row();
        link.addView(homeText(label("market_cocoon_more"), 10, 0xffc6b8f2, true), wrap());
        link.addView(icon("arrow", 0xffc6b8f2), square(14));
        copy.addView(link, spaced(8, 0));
        banner.addView(copy, weighted());
        banner.addView(image(context.getDrawable(R.drawable.market_server)), square(104));
        action(banner, DETAIL, entry.id);
        return banner;
    }

    private View personHeader(Entry entry, String subtitle, boolean withMenu) {
        LinearLayout bar = bar();
        View back = iconButton("back", label("back"), BACK, "");
        back.setBackground(ChatAppearance.floating(context));
        bar.addView(back, square(44));
        LinearLayout person = row();
        pad(person, 5, 4, 10, 4);
        person.setBackground(ChatAppearance.floating(context));
        person.addView(entryArt(entry, 38), square(38));
        LinearLayout copy = column();
        pad(copy, 8, 0, 4, 0);
        copy.addView(homeText(entry.title, 16, theme.text, 650), full());
        copy.addView(homeText(subtitle, 11, theme.muted, 400), spaced(2, 0));
        person.addView(copy, weighted());
        LinearLayout.LayoutParams personSize = weighted();
        personSize.setMarginStart(dp(6));
        personSize.setMarginEnd(dp(6));
        bar.addView(person, personSize);
        if (withMenu) {
            View menu = iconButton("more", label("assistant_menu"), MENU, "assistant");
            menu.setBackground(ChatAppearance.floating(context));
            bar.addView(menu, square(44));
        }
        return bar;
    }

    private View header(String title, boolean back, View... buttons) {
        LinearLayout bar = bar();
        if (back) {
            bar.addView(iconButton("back", label("back"), BACK, ""), square(46));
        }
        TextView heading = text(title, 22, theme.text, true);
        pad(heading, back ? 2 : 8, 0, 2, 0);
        bar.addView(heading, weighted());
        for (View button : buttons) {
            bar.addView(button, wrap());
        }
        return bar;
    }

    private LinearLayout bar() {
        LinearLayout bar = row();
        bar.setMinimumHeight(dp(57));
        pad(bar, 8, 0, 7, 0);
        return bar;
    }

    private View homeHeading(String label, int size, View control) {
        LinearLayout heading = row();
        TextView text = homeText(label, size, theme.text, true);
        if (Build.VERSION.SDK_INT >= 28) {
            text.setAccessibilityHeading(true);
        }
        heading.addView(text, weighted());
        if (control != null) {
            heading.addView(control, wrap());
        }
        return heading;
    }

    private View heading(String label, View control) {
        LinearLayout row = row();
        TextView text = text(label, 20, theme.text, true);
        if (Build.VERSION.SDK_INT >= 28) {
            text.setAccessibilityHeading(true);
        }
        row.addView(text, weighted());
        if (control != null) {
            row.addView(control, wrap());
        }
        return row;
    }

    private View entryArt(Entry entry, int size) {
        String key = entry.artwork;
        FrameLayout frame = new FrameLayout(context);
        frame.setBackground(panel(mix(theme.surface, theme.accent, .13f), size / 4, theme.line));
        Drawable value = key == null || key.isEmpty() ? null : artwork.drawable(key);
        if (value != null) {
            ImageView image = image(value);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(image, new FrameLayout.LayoutParams(MATCH, MATCH));
            frame.setClipToOutline(true);
        } else if (!entry.markLetter.isEmpty()) {
            GradientDrawable surface = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {mix(theme.raised, entry.markTint, .34f), mix(theme.raised, entry.markTint, .08f)});
            surface.setCornerRadius(dp(Math.round(size / 4f)));
            frame.setBackground(surface);
            TextView letter = homeText(entry.markLetter, Math.round(size * .45f), entry.markTint, true);
            letter.setGravity(Gravity.CENTER);
            frame.addView(letter, new FrameLayout.LayoutParams(MATCH, MATCH));
        } else {
            String icon = entry.kind.equals("assistants") ? "sparkle" : entry.kind.equals("bots") ? "bot" : "grid";
            ImageView glyph = icon(icon, theme.accent);
            int glyphSize = dp(size / 2);
            frame.addView(glyph, new FrameLayout.LayoutParams(glyphSize, glyphSize, Gravity.CENTER));
        }
        frame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return frame;
    }

    private View textButton(String title, String description, String event, String id, boolean primary) {
        TextView button = new TextView(context) {
            @Override
            public CharSequence getAccessibilityClassName() {
                return android.widget.Button.class.getName();
            }
        };
        button.setText(title);
        button.setTextColor(primary ? theme.actionText : theme.accent);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(46));
        button.setMinWidth(dp(46));
        pad(button, 10, 5, 10, 5);
        button.setContentDescription(description);
        if (primary) {
            button.setBackground(panel(theme.actionFill, 14, 0));
        }
        action(button, event, id);
        return button;
    }

    private View iconButton(String key, String description, String event, String id) {
        View button = glyphButton(key, description, view -> actions.perform(event, id, view));
        if (!actions.isAvailable(event, id)) {
            button.setEnabled(false);
            button.setOnClickListener(null);
            button.setClickable(false);
        }
        return button;
    }

    private View glyphButton(String key, String description, View.OnClickListener click) {
        FrameLayout frame = new FrameLayout(context) {
            @Override
            public CharSequence getAccessibilityClassName() {
                return android.widget.Button.class.getName();
            }
        };
        frame.setMinimumWidth(dp(46));
        frame.setMinimumHeight(dp(46));
        frame.setContentDescription(description);
        ImageView image = icon(key, theme.muted);
        frame.addView(image, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        clickable(frame, () -> click.onClick(frame));
        return frame;
    }

    private ImageView art(String key, int color) {
        Drawable drawable = key == null || key.isEmpty() ? null : artwork.drawable(key);
        return drawable == null ? icon(key, color) : image(drawable);
    }

    private ImageView icon(String key, int color) {
        return image(DashboardArtwork.icon(context, key, color));
    }

    private ImageView image(Drawable value) {
        ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImageDrawable(value);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private void action(View view, String event, String id) {
        if (!actions.isAvailable(event, id)) {
            view.setEnabled(false);
            view.setClickable(false);
            return;
        }
        clickable(view, () -> actions.perform(event, id, view));
    }

    private void clickable(View view, Runnable click) {
        view.setFocusable(true);
        view.setOnClickListener(ignored -> click.run());
        view.setForeground(new RippleDrawable(
                ColorStateList.valueOf((theme.accent & 0x00ffffff) | 0x26000000),
                null, panel(0xffffffff, 14, 0)));
        if (view instanceof ViewGroup) {
            view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(android.widget.Button.class.getName());
                }
            });
        }
    }

    private View divider() {
        View divider = new View(context);
        divider.setBackgroundColor(theme.line);
        return divider;
    }

    private HorizontalScrollView horizontal() {
        HorizontalScrollView view = new HorizontalScrollView(context);
        view.setHorizontalScrollBarEnabled(false);
        return view;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private TextView text(String text, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        view.setLineSpacing(dp(2), 1f);
        return view;
    }

    private TextView homeText(String value, int size, int color, boolean emphasized) {
        return homeText(value, size, color, emphasized ? 620 : 460);
    }

    private TextView homeText(String value, int size, int color, int weight) {
        TextView label = text(value, size, color, false);
        label.setIncludeFontPadding(false);
        label.setLineSpacing(dp(1), 1f);
        label.setTypeface(ConceptTypography.weight(displayTypeface, weight));
        return label;
    }

    private LinearLayout labeledGlyph(String glyph, String copy, int size, int glyphColor, int textColor) {
        LinearLayout row = row();
        LinearLayout.LayoutParams mark = square(16);
        mark.setMarginEnd(dp(7));
        row.addView(icon(glyph, glyphColor), mark);
        row.addView(homeText(copy, size, textColor, 450), weighted());
        return row;
    }

    private View catalogMetric(String glyph, String value, int color) {
        LinearLayout metric = row();
        pad(metric, 6, 0, 0, 0);
        LinearLayout.LayoutParams mark = square(11);
        mark.setMarginEnd(dp(3));
        metric.addView(icon(glyph, color), mark);
        metric.addView(homeText(value, 10, theme.muted, 420), wrap());
        return metric;
    }

    private LinearLayout marketAction(String text, String leading, boolean primary) {
        LinearLayout action = row();
        action.setGravity(Gravity.CENTER);
        action.setMinimumHeight(dp(primary ? 38 : 32));
        pad(action, 9, 5, 9, 5);
        int ink = primary ? theme.actionText : theme.accent;
        if (!leading.isEmpty()) {
            LinearLayout.LayoutParams mark = square(14);
            mark.setMarginEnd(dp(5));
            action.addView(icon(leading, ink), mark);
        }
        TextView caption = homeText(text, primary ? 12 : 11, ink, 650);
        caption.setGravity(Gravity.CENTER);
        action.addView(caption, wrap());
        action.setBackground(primary ? panel(theme.actionFill, 12, 0) : marketGlass(11));
        action.setContentDescription(text);
        return action;
    }

    private View reviewBars() {
        LinearLayout bars = column();
        bars.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        int[] lengths = {90, 32, 15, 5, 2};
        for (int length : lengths) {
            FrameLayout track = new FrameLayout(context);
            track.setBackground(panel(translucent(theme.muted, .15f), 3, 0));
            View fill = new View(context);
            fill.setBackground(panel(theme.accent, 3, 0));
            track.addView(fill, new FrameLayout.LayoutParams(Math.max(dp(2), dp(57) * length / 100),
                    MATCH, Gravity.START));
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(dp(57), dp(2));
            position.topMargin = dp(3);
            bars.addView(track, position);
        }
        return bars;
    }

    private GradientDrawable marketGlass(int radius) {
        GradientDrawable glass = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {mix(theme.surface, theme.text, .028f), theme.surface});
        glass.setCornerRadius(dp(radius));
        glass.setStroke(dp(1), translucent(theme.line, .09f));
        return glass;
    }

    private int translucent(int color, float alpha) {
        return (color & 0x00ffffff) | (Math.round(alpha * 255) << 24);
    }

    private GradientDrawable tintedPanel(int fill, int tint, float strength,
                                         float centerX, float centerY, int spread, int corner) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{mix(fill, tint, strength), fill});
        shape.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        shape.setGradientCenter(centerX, centerY);
        shape.setGradientRadius(dp(spread));
        shape.setCornerRadius(dp(corner));
        shape.setStroke(dp(1), 0x1ae0ebf0);
        return shape;
    }

    private GradientDrawable panel(int fill, int radius, int stroke) {
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(fill);
        panel.setCornerRadius(dp(radius));
        if (stroke != 0) {
            panel.setStroke(dp(1), stroke);
        }
        return panel;
    }

    private String label(String key) {
        return labels.value(key);
    }

    private void pad(View view, int start, int top, int end, int bottom) {
        view.setPaddingRelative(dp(start), dp(top), dp(end), dp(bottom));
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static int mix(int base, int tint, float fraction) {
        int red = Math.round((base >> 16 & 255) * (1 - fraction) + (tint >> 16 & 255) * fraction);
        int green = Math.round((base >> 8 & 255) * (1 - fraction) + (tint >> 8 & 255) * fraction);
        int blue = Math.round((base & 255) * (1 - fraction) + (tint & 255) * fraction);
        return 0xff000000 | red << 16 | green << 8 | blue;
    }

    private static <T> List<T> copy(List<T> source) {
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private LinearLayout.LayoutParams square(int size) {
        return new LinearLayout.LayoutParams(dp(size), dp(size));
    }

    private static LinearLayout.LayoutParams full() {
        return new LinearLayout.LayoutParams(MATCH, WRAP);
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(WRAP, WRAP);
    }

    private static LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, WRAP, 1f);
    }

    private LinearLayout.LayoutParams spaced(int above, int below) {
        LinearLayout.LayoutParams params = full();
        params.topMargin = dp(above);
        params.bottomMargin = dp(below);
        return params;
    }

    private final class Page {
        final LinearLayout root = column();
        final LinearLayout body = column();
        final ScrollView scroll = new ScrollView(context);

        Page(View header) {
            root.setBackgroundColor(theme.background);
            root.setFocusableInTouchMode(true);
            root.addView(header, full());
            scroll.setFillViewport(true);
            scroll.setClipToPadding(false);
            scroll.setVerticalScrollBarEnabled(false);
            int available = context.getResources().getConfiguration().screenWidthDp;
            int gutter = available > 0 && available < 360 ? 12 : 16;
            pad(body, gutter, 6, gutter, 19);
            FrameLayout frame = new FrameLayout(context);
            int contentWidth = available > 640 ? dp(640) : MATCH;
            frame.addView(body, new FrameLayout.LayoutParams(contentWidth, WRAP,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL));
            scroll.addView(frame, new ScrollView.LayoutParams(MATCH, WRAP));
            root.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1f));
            root.requestFocus();
        }
    }
}
