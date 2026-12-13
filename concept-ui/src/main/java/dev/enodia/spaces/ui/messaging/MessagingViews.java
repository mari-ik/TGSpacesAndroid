package dev.enodia.spaces.ui.messaging;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.enodia.spaces.ui.R;
import dev.enodia.spaces.ui.menu.ConceptPopup;

import dev.enodia.spaces.ui.home.HomeViews;
import dev.enodia.spaces.ui.gifts.GiftArtworkView;
import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

/** Native directory and conversation surfaces. Data and actions are supplied by the caller. */
public final class MessagingViews {
    public static final class Message {
        public final String id;
        public final String text;
        public final String title;
        public final String time;
        public final String date;
        public final String sender;
        public final String forwardedFrom;
        public final String photo;
        public final boolean own;
        public final String sourcePostId;

        public Message(String id, String text, String title, String time, String date,
                       String sender, String forwardedFrom, String photo, boolean own) {
            this(id, text, title, time, date, sender, forwardedFrom, photo, own, "");
        }

        public Message(String id, String text, String title, String time, String date,
                       String sender, String forwardedFrom, String photo, boolean own, String sourcePostId) {
            this.id = id;
            this.text = text;
            this.title = title;
            this.time = time;
            this.date = date;
            this.sender = sender;
            this.forwardedFrom = forwardedFrom;
            this.photo = photo;
            this.own = own;
            this.sourcePostId = sourcePostId;
        }
    }

    public static final class Entry {
        public final IdentityPresentation person;
        public final String heading;
        public final String preview;
        public final String source;
        public final String stamp;
        public final String unreadLabel;
        public final int unread;
        public final boolean muted;
        public final boolean online;
        public final Runnable open;
        private final Consumer<View> menu;
        public final String roomGlyph;
        public final boolean ownPreview;
        public final int contextTint;

        public Entry(IdentityPresentation person, String heading, String preview, String source,
                     String stamp, String unreadLabel, int unread, boolean muted, boolean online,
                     Runnable open, Runnable menu) {
            this(person, heading, preview, source, stamp, unreadLabel, unread, muted, online, open, menu,
                    "", false, 0);
        }

        public Entry(IdentityPresentation person, String heading, String preview, String source,
                     String stamp, String unreadLabel, int unread, boolean muted, boolean online,
                     Runnable open, Runnable menu, boolean discussionRoom, boolean ownPreview, int contextTint) {
            this(person, heading, preview, source, stamp, unreadLabel, unread, muted, online, open, menu,
                    discussionRoom ? "note" : "", ownPreview, contextTint);
        }

        public Entry(IdentityPresentation person, String heading, String preview, String source,
                     String stamp, String unreadLabel, int unread, boolean muted, boolean online,
                     Runnable open, Runnable menu, String roomGlyph, boolean ownPreview, int contextTint) {
            this(person, heading, preview, source, stamp, unreadLabel, unread, muted, online, open,
                    roomGlyph, ownPreview, contextTint, menu == null ? null : anchor -> menu.run());
        }

        public static Entry contact(IdentityPresentation person, String heading, String preview, String stamp,
                                    boolean online, Runnable open, Consumer<View> menu) {
            return new Entry(person, heading, preview, "", stamp, "", 0, false, online, open, "", false, 0, menu);
        }

        private Entry(IdentityPresentation person, String heading, String preview, String source,
                      String stamp, String unreadLabel, int unread, boolean muted, boolean online,
                      Runnable open, String roomGlyph, boolean ownPreview, int contextTint, Consumer<View> menu) {
            this.person = person;
            this.heading = heading;
            this.preview = preview;
            this.source = source;
            this.stamp = stamp;
            this.unreadLabel = unreadLabel;
            this.unread = unread;
            this.muted = muted;
            this.online = online;
            this.open = open;
            this.menu = menu;
            this.roomGlyph = roomGlyph;
            this.ownPreview = ownPreview;
            this.contextTint = contextTint;
        }
    }

    public static final class Control {
        final String label;
        final boolean selected;
        final Consumer<View> click;
        final int count;
        final int icon;
        final String detail;
        final String activeLabel;
        final Runnable clear;

        public Control(String label, boolean selected, Runnable click) {
            this(label, selected, click, 0);
        }

        public Control(String label, boolean selected, Runnable click, int count) {
            this(label, selected, count, 0, null, click == null ? null : anchor -> click.run());
        }

        public static Control option(String label, boolean selected, int icon, String detail,
                                     Consumer<View> click) {
            return new Control(label, selected, 0, icon, detail, click);
        }

        public Control clearable(String activeLabel, Runnable clear) {
            return new Control(label, selected, count, icon, detail, click, activeLabel, clear);
        }

        private Control(String label, boolean selected, int count, int icon, String detail,
                        Consumer<View> click) {
            this(label, selected, count, icon, detail, click, label, null);
        }

        private Control(String label, boolean selected, int count, int icon, String detail,
                        Consumer<View> click, String activeLabel, Runnable clear) {
            this.label = label;
            this.selected = selected;
            this.click = click;
            this.count = count;
            this.icon = icon;
            this.detail = detail;
            this.activeLabel = activeLabel;
            this.clear = clear;
        }
    }

    public static final class StoryStrip {
        final View expanded;
        final List<View> largeMarks;
        final List<View> smallMarks;
        final List<View> details;

        public StoryStrip(View expanded, List<View> largeMarks, List<View> smallMarks, List<View> details) {
            this.expanded = expanded;
            this.largeMarks = new ArrayList<>(largeMarks);
            this.smallMarks = new ArrayList<>(smallMarks);
            this.details = new ArrayList<>(details);
        }
    }

    public interface ConversationActions {
        default void openPublication(String id) {}

        void draftChanged(String draft);
        Message append(String text);
        void save(View anchor, Message message);
    }

    private final Context context;
    private final HomeViews.Theme theme;
    private final IdentityMark.Artwork artwork;
    private final HomeViews.Labels labels;

    public MessagingViews(Context context, HomeViews.Theme theme, IdentityMark.Artwork artwork,
                          HomeViews.Labels labels) {
        this.context = context;
        this.theme = theme;
        this.artwork = artwork;
        this.labels = labels;
    }

    public View directory(String title, IdentityPresentation profile, Runnable scope,
                          String searchHint, String query, Consumer<String> onSearch,
                          List<List<Control>> filters, Supplier<List<Entry>> entries, String empty,
                          int offset, IntConsumer onScroll, Runnable back) {
        return directory(title, profile, scope, searchHint, query, onSearch, filters, entries, empty,
                offset, onScroll, back, null);
    }

    public View directory(String title, IdentityPresentation profile, Runnable scope,
                          String searchHint, String query, Consumer<String> onSearch,
                          List<List<Control>> filters, Supplier<List<Entry>> entries, String empty,
                          int offset, IntConsumer onScroll, Runnable back, Runnable menu) {
        List<Control> controls = filterGroup(filters, 0);
        int groupingIndex = controls.size() - 1;
        List<Control> contactFilters = new ArrayList<>();
        if (profile != null && scope != null) {
            contactFilters.add(new Control(label("contacts_scope"), false, scope));
        }
        if (groupingIndex > 0) {
            contactFilters.addAll(controls.subList(0, groupingIndex));
        }
        return contactsDirectory(title, searchHint, query, onSearch, contactFilters,
                groupingIndex < 0 ? null : controls.get(groupingIndex), entries, empty, offset, onScroll, menu);
    }

    public View contactsDirectory(String title, String searchHint, String query, Consumer<String> onSearch,
                                  List<Control> contactFilters, Control grouping, Supplier<List<Entry>> entries,
                                  String empty, int offset, IntConsumer onScroll, Runnable menu) {
        return directoryPage(title, searchHint, query, onSearch, Collections.emptyList(),
                Collections.emptyList(), contactFilters, grouping, entries, empty, offset, onScroll,
                null, menu == null ? null : view -> menu.run(), false, null);
    }

    public View chatsDirectory(String title, IdentityPresentation profile, Runnable scope,
                               String searchHint, String query, Consumer<String> onSearch,
                               List<List<Control>> filters, Supplier<List<Entry>> entries, String empty,
                               int offset, IntConsumer onScroll, Runnable back, View avatarStrip) {
        return chatsDirectory(title, profile, scope, searchHint, query, onSearch, filters, entries, empty,
                offset, onScroll, back, avatarStrip, null);
    }

    public View chatsDirectory(String title, IdentityPresentation profile, Runnable scope,
                               String searchHint, String query, Consumer<String> onSearch,
                               List<List<Control>> filters, Supplier<List<Entry>> entries, String empty,
                               int offset, IntConsumer onScroll, Runnable back, View avatarStrip, Runnable menu) {
        return anchoredChatsDirectory(profile, scope, searchHint, query, onSearch, filters, entries, empty,
                offset, onScroll, avatarStrip, menu == null ? null : view -> menu.run());
    }

    public View anchoredChatsDirectory(IdentityPresentation profile, Runnable scope, String searchHint,
                                       String query, Consumer<String> onSearch, List<List<Control>> filters,
                                       Supplier<List<Entry>> entries, String empty, int offset, IntConsumer onScroll,
                                       View avatarStrip, Consumer<View> menu) {
        if (avatarStrip == null && profile != null && scope != null) {
            LinearLayout picker = row();
            picker.addView(IdentityMark.avatar(context, profile, artwork, 46), box(46, 46));
            TextView name = directoryText(profile.name, 13, theme.text, true);
            pad(name, 9, 0, 0, 0);
            picker.addView(name, stretch());
            action(picker, label("choose_profile") + ": " + profile.name, scope);
            avatarStrip = picker;
        }
        return directoryPage(label("communication"), searchHint, query, onSearch, filterGroup(filters, 0),
                filterGroup(filters, 1), filterGroup(filters, 2), null, entries, empty, offset, onScroll,
                avatarStrip, menu, true, null);
    }

    public View collapsingChatsDirectory(String searchHint, String query, Consumer<String> onSearch,
                                          List<List<Control>> filters, Supplier<List<Entry>> entries, String empty,
                                          int offset, IntConsumer onScroll, StoryStrip stories, Consumer<View> menu) {
        return directoryPage(label("communication"), searchHint, query, onSearch, filterGroup(filters, 0),
                filterGroup(filters, 1), filterGroup(filters, 2), null, entries, empty, offset, onScroll,
                stories.expanded, menu, true, stories);
    }

    public View chatsAppBar(List<Control> sections, Runnable menu) {
        return communicationAppBar(sections, menu == null ? null : view -> menu.run());
    }

    public View communicationSwitch(List<Control> sections) {
        LinearLayout segment = row();
        segment.setBackground(panel(theme.surface, 21, 0));
        pad(segment, 3, 3, 3, 3);
        for (Control section : sections) {
            TextView option = directoryText(section.label, 11, section.selected ? theme.accent : theme.muted, true);
            option.setSingleLine(true);
            option.setGravity(Gravity.CENTER);
            option.setMinimumHeight(dp(31));
            pad(option, 8, 3, 8, 3);
            option.setSelected(section.selected);
            if (section.selected) option.setBackground(panel(theme.selected, 16, 0));
            if (section.click != null) action(option, null, () -> section.click.accept(option));
            segment.addView(option, wrap());
        }
        return segment;
    }

    public View communicationAppBar(List<Control> sections, Consumer<View> menu) {
        return directoryHeader(label("communication"), sections, label("chats_menu"), menu);
    }

    private View directoryPage(String title, String searchHint, String query, Consumer<String> onSearch,
                               List<Control> sections, List<Control> folders, List<Control> filters,
                               Control grouping, Supplier<List<Entry>> entries, String empty, int offset,
                               IntConsumer onScroll, View avatarStrip, Consumer<View> menu, boolean chats,
                               StoryStrip stories) {
        LinearLayout page = page();
        FrameLayout chatRoot = chats ? new FrameLayout(context) : null;
        ScrollView list = scroll();
        EditText search = input(searchHint, query, false, 100);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setTextSize(13);
        search.setIncludeFontPadding(false);
        pad(search, 0, 6, 9, 6);
        search.setMinHeight(dp(38));
        ChatDirectoryCollapse collapse = stories == null ? null
                : new ChatDirectoryCollapse(context, chatRoot, list, search, stories, label("expand_avatar_shortcuts"));
        page.addView(directoryHeader(title, sections, label(chats ? "chats_menu" : "contacts_menu"),
                menu, collapse), full());
        if (!chats) {
            View rule = new View(context);
            rule.setBackgroundColor(0x15e0ebf0);
            page.addView(rule, new LinearLayout.LayoutParams(MATCH, dp(1)));
        }

        LinearLayout content = column();
        if (avatarStrip != null) {
            content.addView(avatarStrip, insets(14, 8, 0, 8));
        }
        LinearLayout searchField = row();
        searchField.setBackground(panel(0xff151a1c, 22, 0));
        pad(searchField, 11, 0, 0, 0);
        ImageView searchMark = glyph(R.drawable.directory_icon_search, theme.muted);
        LinearLayout.LayoutParams searchMarkSize = box(17, 17);
        searchMarkSize.setMarginEnd(dp(8));
        searchField.addView(searchMark, searchMarkSize);
        searchField.addView(search, stretch());
        LinearLayout searchToolbar = row();
        searchToolbar.addView(searchField, stretch());
        if (!filters.isEmpty()) {
            String caption = label(chats ? "chat_filters" : "contact_filters");
            ImageView filter = tool(R.drawable.dashboard_icon_sliders, caption, anySelected(filters));
            action(filter, caption, () -> showDirectoryOptions(filter, caption, filters));
            LinearLayout.LayoutParams position = box(40, 40);
            position.setMarginStart(dp(4));
            searchToolbar.addView(filter, position);
        }
        if (grouping != null && grouping.click != null) {
            String caption = label("grouping") + ": " + grouping.label;
            ImageView group = tool(R.drawable.dashboard_icon_layers, caption, grouping.selected);
            action(group, caption, () -> grouping.click.accept(group));
            searchToolbar.addView(group, box(40, 40));
        }
        LinearLayout toolsParent = chats ? content : page;
        toolsParent.addView(searchToolbar, insets(15, chats ? 2 : 11, 12, 7));
        if (!folders.isEmpty()) {
            content.addView(directoryControls(folders), insets(15, 1, 0, 5));
        }
        List<Control> active = new ArrayList<>();
        for (Control filter : filters) {
            if (filter.selected) {
                active.add(filter);
            }
        }
        if (!active.isEmpty()) {
            toolsParent.addView(directoryControls(active), insets(15, 1, 0, 5));
        }
        LinearLayout results = column();
        results.setClipChildren(false);
        results.setClipToPadding(false);
        pad(results, 14, 2, 12, chats ? 62 : 13);
        content.addView(results, full());
        list.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        page.addView(list, fillHeight());

        Runnable render = () -> {
            results.removeAllViews();
            List<Entry> visible = entries.get();
            for (Entry entry : visible) {
                if (!entry.heading.isEmpty()) {
                    TextView section = directoryText(entry.heading, 14, theme.accent, true);
                    if (Build.VERSION.SDK_INT >= 28) {
                        section.setAccessibilityHeading(true);
                    }
                    results.addView(section, insets(4, 13, 0, 5));
                }
                results.addView(directoryRow(entry, chats), full());
            }
            if (visible.isEmpty()) {
                results.addView(empty(empty), insets(0, 24, 0, 0));
            }
        };
        render.run();
        watch(search, value -> {
            onSearch.accept(value);
            render.run();
            list.scrollTo(0, 0);
        });
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        if (!chats) {
            restore(list, offset, null, onScroll);
            return page;
        }
        chatRoot.addView(page, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (collapse == null) {
            restore(list, offset, null, onScroll);
        } else {
            collapse.attach(searchToolbar, offset);
            list.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
                collapse.update();
                onScroll.accept(y);
            });
        }
        ImageView create = glyph(R.drawable.dashboard_icon_plus, 0xfff2f8fa);
        pad(create, 10, 10, 10, 10);
        create.setScaleType(ImageView.ScaleType.FIT_CENTER);
        create.setBackground(panel(0xff3e859a, 22, 0x4099d6e8));
        create.setElevation(dp(3));
        create.setContentDescription(label("create_chat"));
        create.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        // The pinned demo shows this affordance without a create-chat action.
        create.setEnabled(false);
        create.setClickable(true);
        FrameLayout.LayoutParams button = new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.END | Gravity.BOTTOM);
        button.setMarginEnd(dp(14));
        button.bottomMargin = dp(14);
        chatRoot.addView(create, button);
        return chatRoot;
    }

    private View directoryHeader(String title, List<Control> sections, String menuDescription,
                                 Consumer<View> menu) {
        return directoryHeader(title, sections, menuDescription, menu, null);
    }

    private View directoryHeader(String title, List<Control> sections, String menuDescription,
                                 Consumer<View> menu, ChatDirectoryCollapse collapse) {
        LinearLayout bar = row();
        bar.setMinimumHeight(dp(52));
        pad(bar, 14, 2, 8, 2);
        ImageView logo = glyph(R.drawable.dashboard_telegram_mark, 0);
        bar.addView(logo, box(19, 19));
        LinearLayout brand = column();
        pad(brand, 6, 0, 3, 0);
        TextView name = directoryText("Telegram", 16, theme.text, true);
        name.setSingleLine(true);
        brand.addView(name, full());
        TextView subtitle = directoryText(title, 9, theme.muted, false);
        subtitle.setSingleLine(true);
        brand.addView(subtitle, insets(0, 2, 0, 0));
        if (collapse != null) {
            name.setEllipsize(TextUtils.TruncateAt.END);
            subtitle.setEllipsize(TextUtils.TruncateAt.END);
        }
        bar.addView(brand, stretch());
        View segment = null;
        if (!sections.isEmpty()) {
            segment = communicationSwitch(sections);
            bar.addView(segment, wrap());
        }
        if (menu != null) {
            ImageView overflow = tool(R.drawable.dashboard_icon_more, menuDescription, false);
            action(overflow, menuDescription, () -> menu.accept(overflow));
            bar.addView(overflow, box(36, 44));
        }
        if (collapse == null) {
            return bar;
        }
        ImageView compactSearch = tool(R.drawable.directory_icon_search, label("compact_chat_search"), false);
        return collapse.bindBar(bar, logo, brand, name, subtitle, segment, compactSearch, menu != null);
    }

    private HorizontalScrollView directoryControls(List<Control> controls) {
        HorizontalScrollView strip = new HorizontalScrollView(context);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout row = row();
        for (Control control : controls) {
            LinearLayout chip = row();
            chip.setMinimumHeight(dp(28));
            chip.setSelected(control.selected);
            pad(chip, 9, 3, 9, 3);
            chip.setBackground(panel(control.selected ? 0xff203237 : 0xff15191b, 17, 0));
            chip.addView(directoryText(control.activeLabel, 11, control.selected ? theme.accent : theme.text, true),
                    wrap());
            if (control.count > 0) {
                TextView count = directoryText(Integer.toString(control.count), 9, theme.accent, true);
                pad(count, 5, 2, 5, 2);
                count.setBackground(panel(0xff243639, 9, 0));
                LinearLayout.LayoutParams countPosition = wrap();
                countPosition.setMarginStart(dp(5));
                chip.addView(count, countPosition);
            }
            if (control.clear != null) {
                LinearLayout.LayoutParams position = box(12, 12);
                position.setMarginStart(dp(5));
                chip.addView(glyph(R.drawable.concept_popup_close, theme.accent), position);
                action(chip, label("clear") + ": " + control.activeLabel, control.clear);
            } else if (control.click != null) {
                action(chip, null, () -> control.click.accept(chip));
            }
            LinearLayout.LayoutParams position = wrap();
            position.setMarginEnd(dp(5));
            row.addView(chip, position);
        }
        strip.addView(row, new HorizontalScrollView.LayoutParams(WRAP, WRAP));
        return strip;
    }

    private void showDirectoryOptions(View anchor, String title, List<Control> controls) {
        List<Control> options = new ArrayList<>();
        for (Control control : controls) {
            if (control.click != null) {
                options.add(control);
            }
        }
        String[] names = new String[options.size()];
        String[] details = new String[options.size()];
        int[] icons = new int[options.size()];
        boolean[] checks = new boolean[options.size()];
        for (int index = 0; index < options.size(); index++) {
            Control option = options.get(index);
            names[index] = option.label;
            details[index] = option.detail;
            icons[index] = option.icon;
            checks[index] = option.selected;
        }
        ConceptPopup.options(context, anchor, title, names, icons, details, checks,
                index -> options.get(index).click.accept(anchor));
    }

    private static List<Control> filterGroup(List<List<Control>> rows, int index) {
        return index < rows.size() ? rows.get(index) : Collections.emptyList();
    }

    private static boolean anySelected(List<Control> controls) {
        for (Control control : controls) {
            if (control.selected) {
                return true;
            }
        }
        return false;
    }

    public View conversation(IdentityPresentation person, String subtitle, List<Message> messages,
                             String focusMessageId, boolean channel, boolean group, boolean canWrite,
                             ChatAppearance.Palette palette, String pendingDraft, int offset,
                             IntConsumer onScroll, Runnable back, Runnable profile, ConversationActions actions) {
        return conversation(person, subtitle, messages, focusMessageId, channel, group, canWrite,
                palette, pendingDraft, offset, onScroll, back, profile, null, actions);
    }

    public View conversation(IdentityPresentation person, String subtitle, List<Message> messages,
                             String focusMessageId, boolean channel, boolean group, boolean canWrite,
                             ChatAppearance.Palette palette, String pendingDraft, int offset,
                             IntConsumer onScroll, Runnable back, Runnable profile, Consumer<View> roomMenu,
                             ConversationActions actions) {
        return conversation(person, subtitle, messages, focusMessageId, channel, group, canWrite,
                false, palette, pendingDraft, offset, onScroll, back, profile, roomMenu, actions);
    }

    public View conversation(IdentityPresentation person, String subtitle, List<Message> messages,
                             String focusMessageId, boolean channel, boolean group, boolean canWrite,
                             boolean readOnlyComposer, ChatAppearance.Palette palette, String pendingDraft, int offset,
                             IntConsumer onScroll, Runnable back, Runnable profile, Consumer<View> roomMenu,
                             ConversationActions actions) {
        LinearLayout page = page();
        page.setBackground(ChatAppearance.wallpaper(context, palette));
        LinearLayout header = row();
        pad(header, 8, 8, 10, 8);
        TextView backButton = button("‹", label("back"), back);
        backButton.setBackground(ChatAppearance.floating(context));
        header.addView(backButton, box(44, 46));
        LinearLayout identity = row();
        pad(identity, 7, 4, 12, 4);
        identity.setBackground(ChatAppearance.floating(context));
        identity.addView(IdentityMark.avatar(context, person, artwork, 38), box(38, 38));
        LinearLayout details = column();
        pad(details, 9, 0, 0, 0);
        details.addView(IdentityMark.name(context, person, artwork, 17, theme.text, false), full());
        if (!subtitle.isEmpty()) {
            details.addView(text(subtitle, 12, theme.muted, false), full());
        }
        identity.addView(details, stretch());
        if (profile != null) {
            String destination = label(group || channel ? "open_space" : "open_profile");
            action(identity, destination + ": " + person.name, profile);
        }
        LinearLayout.LayoutParams identitySize = stretch();
        identitySize.setMarginStart(dp(7));
        header.addView(identity, identitySize);
        if (roomMenu != null) {
            String menuLabel = label(group || channel ? "room_menu" : "conversation_menu");
            ImageView overflow = tool(R.drawable.dashboard_icon_more, menuLabel, false);
            overflow.setBackground(ChatAppearance.floating(context));
            action(overflow, menuLabel, () -> roomMenu.accept(overflow));
            LinearLayout.LayoutParams menuSize = box(44, 46);
            menuSize.setMarginStart(dp(7));
            header.addView(overflow, menuSize);
        }
        page.addView(header, full());

        ScrollView history = scroll();
        LinearLayout content = column();
        pad(content, 12, 4, 12, 12);
        history.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        page.addView(history, fillHeight());
        View focus = null;
        if (!channel && !messages.isEmpty()) {
            content.addView(dateLabel(label("today")), insets(0, 4, 0, 7));
        }
        for (Message message : messages) {
            View bubble = addMessage(content, message, person, channel, group, palette, actions);
            if (message.id.equals(focusMessageId)) {
                focus = bubble;
                bubble.setSelected(true);
            }
        }
        TextView empty = empty(label("empty_conversation"));
        if (messages.isEmpty()) {
            content.addView(empty, insets(0, 28, 0, 0));
        }

        if (readOnlyComposer) {
            page.addView(readOnlyComposer(), insets(10, 3, 10, 8));
        } else if (canWrite) {
            LinearLayout composer = row();
            pad(composer, 9, 2, 3, 2);
            composer.setBackground(ChatAppearance.composer(context));
            EditText input = input(label("draft_hint"), pendingDraft, true, 1200);
            input.setMinHeight(dp(47));
            composer.addView(input, stretch());
            TextView append = button("➤", label("append_message"), () -> {
                Message added = actions.append(input.getText().toString());
                if (added == null) {
                    return;
                }
                if (empty.getParent() == content) {
                    content.removeView(empty);
                    content.addView(dateLabel(label("today")), insets(0, 4, 0, 7));
                }
                addMessage(content, added, person, channel, group, palette, actions);
                input.getText().clear();
                history.post(() -> scrollToLatest(history));
            });
            append.setEnabled(!pendingDraft.trim().isEmpty());
            watch(input, value -> {
                actions.draftChanged(value);
                append.setEnabled(!value.trim().isEmpty());
            });
            append.setTextColor(theme.actionText);
            append.setBackground(panel(theme.accent, 24, 0));
            composer.addView(append, box(44, 44));
            page.addView(composer, insets(10, 3, 10, 8));
        }
        page.setFocusableInTouchMode(true);
        page.requestFocus();
        restore(history, offset, focus, onScroll);
        return page;
    }

    private View readOnlyComposer() {
        LinearLayout composer = row();
        composer.setMinimumHeight(dp(47));
        pad(composer, 3, 2, 3, 2);
        composer.setBackground(ChatAppearance.composer(context));

        ImageView attachment = tool(R.drawable.chat_composer_attach, label("attach_photo"), false);
        composer.addView(attachment, box(39, 43));

        TextView hint = directoryText(label("message_hint"), 14, theme.muted, false);
        hint.setContentDescription(label("message_field"));
        hint.setSingleLine(true);
        hint.setEllipsize(TextUtils.TruncateAt.END);
        composer.addView(hint, stretch());

        ImageView microphone = tool(R.drawable.chat_composer_microphone, label("voice_message"), false);
        microphone.setEnabled(false);
        microphone.setAlpha(.65f);
        composer.addView(microphone, box(41, 43));
        return composer;
    }

    private static final Pattern MINUTES = Pattern.compile("(\\d+)\\s*(?:минут|minutes?)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private View directoryRow(Entry entry, boolean chats) {
        LinearLayout frame = row();
        frame.setClipChildren(false);
        LinearLayout body = row();
        body.setClipChildren(false);
        body.setClipToPadding(false);
        pad(body, entry.contextTint == 0 ? 0 : 7, 7, 4, 7);
        body.setMinimumHeight(dp(chats ? 65 : 60));
        body.addView(directoryAvatar(entry, chats), box(38, 38));

        LinearLayout copy = column();
        pad(copy, 8, 0, 0, 0);
        LinearLayout headline = row();
        headline.addView(IdentityMark.name(context, entry.person, artwork, 15, theme.text, false), stretch());
        if (chats) {
            if (!entry.stamp.isEmpty()) {
                TextView stamp = directoryText(entry.stamp, 10, 0xff7e898f, false);
                LinearLayout.LayoutParams position = wrap();
                position.setMarginStart(dp(4));
                headline.addView(stamp, position);
            }
            if (entry.unread > 0) {
                TextView badge = directoryText(Integer.toString(entry.unread), 9, 0xfff2f8fa, true);
                badge.setGravity(Gravity.CENTER);
                badge.setMinWidth(dp(15));
                pad(badge, 4, 2, 4, 2);
                badge.setBackground(panel(entry.muted ? 0xff273138 : 0xff377d91, 12, 0));
                badge.setContentDescription(entry.unreadLabel);
                LinearLayout.LayoutParams position = wrap();
                position.setMarginStart(dp(5));
                headline.addView(badge, position);
            }
        } else if (!entry.stamp.isEmpty()) {
            TextView status = directoryText(contactStatus(entry), 9, entry.online ? 0xff9adde1 : theme.muted, true);
            pad(status, 5, 3, 5, 3);
            status.setBackground(panel(entry.online ? 0xff1d3839 : 0xff26292b, 7, 0));
            status.setContentDescription(entry.stamp);
            LinearLayout.LayoutParams position = wrap();
            position.setMarginStart(dp(4));
            headline.addView(status, position);
        }
        copy.addView(headline, full());

        LinearLayout trailing = row();
        TextView preview = directoryText(entry.preview, 13, theme.muted, false);
        preview.setSingleLine(true);
        preview.setEllipsize(TextUtils.TruncateAt.END);
        if (entry.ownPreview) {
            int prefix = entry.preview.indexOf(": ");
            if (prefix > 0) {
                SpannableString caption = new SpannableString(entry.preview);
                caption.setSpan(new ForegroundColorSpan(theme.accent), 0, prefix + 1, 0);
                preview.setText(caption);
            }
        }
        trailing.addView(preview, stretch());
        if (chats && entry.ownPreview) {
            LinearLayout.LayoutParams position = box(13, 13);
            position.setMarginStart(dp(5));
            trailing.addView(glyph(R.drawable.directory_icon_checks, theme.accent), position);
        }
        copy.addView(trailing, insets(0, 2, 0, 0));
        if (!entry.source.isEmpty()) {
            TextView source = directoryText(entry.source, 10, theme.muted, false);
            source.setSingleLine(true);
            source.setEllipsize(TextUtils.TruncateAt.END);
            copy.addView(source, insets(0, 4, 0, 0));
        }
        body.addView(copy, stretch());
        String description = entry.person.name + ", " + entry.preview;
        if (!entry.source.isEmpty()) {
            description += ", " + entry.source;
        }
        if (!chats && !entry.stamp.isEmpty()) {
            description += ", " + entry.stamp;
        }
        if (entry.unread > 0) {
            description += ", " + entry.unreadLabel;
        }
        action(body, description, entry.open);
        FrameLayout shaped = new FrameLayout(context);
        shaped.setClipChildren(false);
        shaped.setClipToPadding(false);
        shaped.addView(body, new FrameLayout.LayoutParams(MATCH, WRAP));
        if (chats && entry.contextTint != 0) {
            View stripe = new View(context);
            stripe.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            stripe.setBackground(panel(entry.contextTint, 2, 0));
            FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(dp(2), MATCH, Gravity.START);
            position.topMargin = dp(4);
            position.bottomMargin = dp(4);
            shaped.addView(stripe, position);
        }
        frame.addView(shaped, stretch());
        if (entry.menu != null) {
            String menuLabel = label("contact_actions") + ": " + entry.person.name;
            ImageView overflow = tool(R.drawable.dashboard_icon_more, menuLabel, false);
            action(overflow, menuLabel, () -> entry.menu.accept(overflow));
            frame.addView(overflow, box(34, 44));
        }
        return frame;
    }

    private View directoryAvatar(Entry entry, boolean chats) {
        FrameLayout avatar = new FrameLayout(context);
        avatar.setClipChildren(false);
        avatar.setClipToPadding(false);
        if (entry.roomGlyph.isEmpty()) {
            IdentityPresentation person = entry.person;
            Drawable gift = chats && !person.avatarGift.isEmpty() ? artwork.drawable(person.avatarGift) : null;
            avatar.addView(IdentityMark.avatar(context,
                    gift == null ? person : person.withGifts(person.nameGift, ""), artwork, 38),
                    new FrameLayout.LayoutParams(MATCH, MATCH));
            if (gift != null) {
                ImageView mark = new GiftArtworkView(context);
                mark.setImageDrawable(gift);
                mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
                mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(dp(24), dp(24),
                        Gravity.START | Gravity.BOTTOM);
                position.setMarginStart(-dp(6));
                position.bottomMargin = -dp(2);
                avatar.addView(mark, position);
            }
        } else {
            ImageView room = glyph(roomResource(entry.roomGlyph), 0xffa4acb1);
            pad(room, 8, 8, 8, 8);
            room.setBackground(panel(0xff25292d, 13, 0));
            avatar.addView(room, new FrameLayout.LayoutParams(MATCH, MATCH));
            ImageView members = glyph(R.drawable.dashboard_icon_users, 0xffa4acb1);
            pad(members, 2, 2, 2, 2);
            members.setBackground(panel(0xff263034, 7, theme.background));
            avatar.addView(members, new FrameLayout.LayoutParams(dp(15), dp(15), Gravity.BOTTOM | Gravity.END));
        }
        if (entry.online) {
            View ring = new View(context);
            ring.setBackground(panel(0xff64d8a5, 8, theme.background));
            FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(dp(10), dp(10), Gravity.END | Gravity.BOTTOM);
            position.setMarginEnd(dp(1));
            avatar.addView(ring, position);
        }
        return avatar;
    }

    private static int roomResource(String glyph) {
        switch (glyph) {
            case "book": return R.drawable.directory_icon_book;
            case "chat": return R.drawable.dashboard_icon_chat;
            case "broadcast": return R.drawable.directory_icon_broadcast;
            case "file": return R.drawable.directory_icon_file;
            default: return R.drawable.directory_icon_note;
        }
    }

    private String contactStatus(Entry entry) {
        if (entry.online) {
            return label("online");
        }
        Matcher minutes = MINUTES.matcher(entry.stamp);
        return minutes.find() ? minutes.group(1) + " " + label("minute_suffix") : label("recently");
    }

    private TextView directoryText(String value, int size, int color, boolean emphasized) {
        TextView text = text(value, size, color, false);
        text.setIncludeFontPadding(false);
        if (emphasized) {
            text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        return text;
    }

    private ImageView glyph(int resource, int color) {
        ImageView image = new ImageView(context);
        image.setImageResource(resource);
        if (color != 0) {
            image.setImageTintList(ColorStateList.valueOf(color));
        }
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private ImageView tool(int resource, String description, boolean active) {
        ImageView tool = glyph(resource, active ? theme.accent : theme.muted);
        tool.setScaleType(ImageView.ScaleType.FIT_CENTER);
        tool.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        tool.setContentDescription(description);
        tool.setSelected(active);
        pad(tool, 11, 11, 11, 11);
        if (active) {
            tool.setBackground(panel(0xff213136, 20, 0));
        }
        return tool;
    }

    private View addMessage(LinearLayout content, Message message, IdentityPresentation person,
                            boolean channel, boolean group, ChatAppearance.Palette palette,
                            ConversationActions actions) {
        if (!message.date.isEmpty()) {
            content.addView(dateLabel(message.date), insets(0, 7, 0, 5));
        }
        LinearLayout line = row();
        line.setGravity(message.own ? Gravity.END : Gravity.START);
        if (!channel) {
            pad(line, message.own ? 44 : 0, 0, message.own ? 0 : 44, 0);
        }
        LinearLayout bubble = column();
        pad(bubble, 10, 8, 10, 6);
        bubble.setBackground(ChatAppearance.bubble(context, palette, message.own));
        if (channel || group && !message.own && !message.sender.isEmpty()) {
            bubble.addView(text(channel ? person.name : message.sender, 13, theme.accent, true), full());
        }
        if (!message.forwardedFrom.isEmpty()) {
            bubble.addView(text(label("forwarded_from") + " " + message.forwardedFrom,
                    12, theme.accent, false), full());
        }
        if (!message.sourcePostId.isEmpty()) {
            String open = label("open_publication");
            bubble.addView(button(open, open, () -> actions.openPublication(message.sourcePostId)),
                    insets(0, 3, 0, 3));
        }
        Drawable photo = message.photo.isEmpty() ? null : artwork.drawable(message.photo);
        if (photo != null) {
            ImageView image = new ImageView(context);
            image.setImageDrawable(photo);
            image.setAdjustViewBounds(true);
            image.setMaxHeight(dp(240));
            image.setContentDescription(label("message_photo"));
            bubble.addView(image, insets(0, 4, 0, 4));
        }
        if (!message.title.isEmpty()) {
            bubble.addView(text(message.title, 15, theme.text, true), insets(0, 4, 0, 4));
        }
        if (!message.text.isEmpty()) {
            TextView paragraph = text(message.text, 15, message.own ? 0xffffffff : theme.text, false);
            paragraph.setIncludeFontPadding(false);
            paragraph.setLineSpacing(dp(2), 1f);
            bubble.addView(paragraph, full());
        }
        if (!message.time.isEmpty()) {
            int stampColor = message.own ? 0xf0ffffff : theme.muted;
            LinearLayout stamp = row();
            stamp.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView time = text(message.time, 10, stampColor, false);
            time.setIncludeFontPadding(false);
            stamp.addView(time, wrap());
            if (message.own) {
                LinearLayout.LayoutParams checkPosition = box(12, 12);
                checkPosition.setMarginStart(dp(3));
                stamp.addView(glyph(R.drawable.directory_icon_checks, stampColor), checkPosition);
            }
            bubble.addView(stamp, insets(0, 3, 0, 0));
        }
        Runnable menu = () -> ConceptPopup.choose(context, bubble, label("message_actions"),
                new String[]{label("save_message")}, new int[]{R.drawable.dashboard_icon_bookmark},
                null, -1, index -> actions.save(bubble, message));
        String summary = message.title.isEmpty() ? message.text : message.title;
        action(bubble, summary.isEmpty() ? label("message_actions") : summary, menu);
        bubble.setOnLongClickListener(ignored -> {
            menu.run();
            return true;
        });
        line.addView(bubble, new LinearLayout.LayoutParams(channel ? MATCH : WRAP, WRAP));
        content.addView(line, insets(0, 3, 0, 3));
        return line;
    }

    private void restore(ScrollView scroll, int initial, View focus, IntConsumer onScroll) {
        scroll.post(() -> {
            if (focus != null) {
                scroll.scrollTo(0, Math.max(0, focus.getTop() - dp(8)));
            } else if (initial < 0) {
                scrollToLatest(scroll);
            } else {
                scroll.scrollTo(0, initial);
            }
            scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
                if (scroll.canScrollVertically(-1) || scroll.canScrollVertically(1)) {
                    onScroll.accept(y);
                }
            });
        });
    }

    private static void scrollToLatest(ScrollView scroll) {
        View content = scroll.getChildAt(0);
        int visibleHeight = scroll.getHeight() - scroll.getPaddingTop() - scroll.getPaddingBottom();
        scroll.scrollTo(0, Math.max(0, content.getHeight() - visibleHeight));
    }

    private View dateLabel(String date) {
        FrameLayout container = new FrameLayout(context);
        TextView view = text(date, 12, theme.muted, true);
        view.setGravity(Gravity.CENTER);
        pad(view, 12, 5, 12, 5);
        view.setBackground(panel(theme.surface, 20, 0));
        container.addView(view, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER));
        return container;
    }

    private TextView empty(String message) {
        TextView view = text(message, 15, theme.muted, false);
        view.setGravity(Gravity.CENTER);
        pad(view, 12, 7, 12, 7);
        return view;
    }

    public void searchRoomMessages(List<Message> messages, String closeLabel, Consumer<Message> open) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout content = column();
        pad(content, 14, 8, 14, 14);
        LinearLayout header = row();
        header.addView(directoryText(label("room_search_title"), 15, theme.text, true), stretch());
        ImageView close = tool(R.drawable.concept_popup_close, closeLabel, false);
        action(close, closeLabel, dialog::dismiss);
        header.addView(close, box(42, 42));
        content.addView(header, full());

        EditText query = input(label("message_field"), "", false, 120);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH | (Build.VERSION.SDK_INT >= 26 ? EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING : 0));
        query.setMinHeight(dp(42));
        pad(query, 12, 5, 12, 5);
        query.setBackground(panel(theme.raised, 14, theme.line));
        content.addView(query, insets(0, 3, 0, 0));
        LinearLayout results = column();
        content.addView(results, full());
        Locale locale = Build.VERSION.SDK_INT >= 24
                ? context.getResources().getConfiguration().getLocales().get(0) : Locale.getDefault();
        watch(query, value -> {
            results.removeAllViews();
            String needle = value.trim().toLowerCase(locale);
            if (needle.isEmpty()) {
                return;
            }
            for (Message message : messages) {
                String caption = message.title.isEmpty() ? message.text
                        : message.text.isEmpty() ? message.title : message.title + "\n" + message.text;
                if (!caption.toLowerCase(locale).contains(needle)) {
                    continue;
                }
                LinearLayout result = column();
                result.setMinimumHeight(dp(44));
                pad(result, 4, 7, 4, 7);
                TextView preview = directoryText(caption, 13, theme.text, false);
                preview.setMaxLines(3);
                preview.setEllipsize(TextUtils.TruncateAt.END);
                result.addView(preview, full());
                if (!message.time.isEmpty()) {
                    result.addView(directoryText(message.time, 10, theme.muted, false), insets(0, 3, 0, 0));
                }
                action(result, null, () -> {
                    dialog.dismiss();
                    open.accept(message);
                });
                results.addView(result, full());
            }
            if (results.getChildCount() == 0) {
                results.addView(directoryText(label("room_search_empty"), 13, theme.muted, false),
                        insets(4, 12, 4, 4));
            }
        });

        ScrollView sheet = scroll();
        sheet.setBackground(panel(theme.surface, 18, theme.line));
        sheet.setClipToOutline(true);
        sheet.addView(content, new ScrollView.LayoutParams(MATCH, WRAP));
        dialog.setContentView(sheet);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(0x00000000));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        query.requestFocus();
        dialog.show();
        int width = context.getResources().getConfiguration().screenWidthDp - 24;
        window.setLayout(dp(Math.min(340, width)), WRAP);
    }

    private EditText input(String hint, String value, boolean multiline, int limit) {
        EditText input = new EditText(context);
        input.setHint(hint);
        input.setText(value);
        input.setTextColor(theme.text);
        input.setHintTextColor(theme.muted);
        input.setTextSize(15);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
        int type = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        input.setInputType(multiline ? type | InputType.TYPE_TEXT_FLAG_MULTI_LINE : type);
        input.setSingleLine(!multiline);
        input.setMaxLines(multiline ? 4 : 1);
        input.setImeOptions((Build.VERSION.SDK_INT >= 26 ? EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING : 0));
        if (Build.VERSION.SDK_INT >= 26) {
            input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        input.setBackground(null);
        return input;
    }

    private void watch(EditText input, Consumer<String> changed) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                changed.accept(s.toString());
            }
            @Override public void afterTextChanged(Editable text) {}
        });
    }

    private TextView button(String caption, String description, Runnable click) {
        TextView view = text(caption, 14, theme.accent, true);
        pad(view, 10, 4, 10, 4);
        view.setMinHeight(dp(44));
        view.setGravity(Gravity.CENTER);
        if (click != null) {
            action(view, description, click);
        }
        return view;
    }

    private void action(View view, String description, Runnable click) {
        view.setOnClickListener(ignored -> click.run());
        view.setFocusable(true);
        if (description != null) {
            view.setContentDescription(description);
        }
        view.setForeground(new RippleDrawable(ColorStateList.valueOf(0x3399d6e8), null,
                panel(0xffffffff, 14, 0)));
        view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.Button.class.getName());
            }
        });
    }

    private LinearLayout page() {
        LinearLayout view = column();
        view.setBackgroundColor(theme.background);
        return view;
    }

    private ScrollView scroll() {
        ScrollView view = new ScrollView(context);
        view.setVerticalScrollBarEnabled(false);
        return view;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(context);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String caption, int size, int tint, boolean bold) {
        TextView view = new TextView(context);
        view.setText(caption);
        view.setTextSize(size);
        view.setTextColor(tint);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable panel(int color, int radius, int border) {
        GradientDrawable view = new GradientDrawable();
        view.setColor(color);
        view.setCornerRadius(dp(radius));
        if (border != 0) {
            view.setStroke(dp(1), border);
        }
        return view;
    }

    private String label(String key) {
        return labels.value(key);
    }

    private void pad(View view, int left, int top, int right, int bottom) {
        view.setPaddingRelative(dp(left), dp(top), dp(right), dp(bottom));
    }

    private int dp(int size) {
        return Math.round(size * context.getResources().getDisplayMetrics().density);
    }

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private LinearLayout.LayoutParams box(int width, int height) {
        return new LinearLayout.LayoutParams(dp(width), height == WRAP ? WRAP : dp(height));
    }

    private static LinearLayout.LayoutParams full() {
        return new LinearLayout.LayoutParams(MATCH, WRAP);
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(WRAP, WRAP);
    }

    private static LinearLayout.LayoutParams stretch() {
        return new LinearLayout.LayoutParams(0, WRAP, 1f);
    }

    private static LinearLayout.LayoutParams fillHeight() {
        return new LinearLayout.LayoutParams(MATCH, 0, 1f);
    }

    private LinearLayout.LayoutParams insets(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = full();
        params.setMarginStart(dp(left));
        params.setMarginEnd(dp(right));
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        return params;
    }
}
