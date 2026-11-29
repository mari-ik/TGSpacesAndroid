package dev.enodia.spaces.demo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.space.SpaceViews;
import dev.enodia.spaces.ui.menu.ConceptPopup;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

import static dev.enodia.spaces.demo.SpaceSession.Tab.*;

final class SpaceFlow {
    interface Host {
        void back();
        void render();
        void open(String route);
        RoomPreview roomPreview(SpaceData.Space space, SpaceData.Room room);
        void shareSpace(String spaceId);
        void showHomeMenu(String destination, View anchor);
        void pickSpaceArtwork(Consumer<Bitmap> selection);

        View spaceCommunicationAppBar();

        default View spaceStories() { return null; }

        default View gifts(String spaceId) {
            return null;
        }

        default View brandGifts(String spaceId) {
            return null;
        }

        default IdentityPresentation spaceIdentity(String spaceId) {
            return null;
        }

        ParticipantProfile participantProfile(String profileId);

        default View publicationCard(String id) {
            return null;
        }

        default List<String> authoredSpacePosts(String spaceId) {
            return java.util.Collections.emptyList();
        }

        default View publicationActions(String id) {
            return null;
        }

        default boolean openPost(String postId) {
            return false;
        }
    }

    static final class ParticipantProfile {
        final String id;
        final IdentityPresentation identity;
        final String occupation;
        final boolean online;

        ParticipantProfile(String id, IdentityPresentation identity, String occupation, boolean online) {
            this.id = id;
            this.identity = identity;
            this.occupation = occupation;
            this.online = online;
        }
    }

    private static final class Participant {
        final ParticipantProfile profile;
        final int role;
        final String selfLabel;

        Participant(ParticipantProfile profile, int role, String selfLabel) {
            this.profile = profile;
            this.role = role;
            this.selfLabel = selfLabel;
        }
    }

    static final class RoomPreview {
        final SpaceData.Room room;
        final int unread;
        final long activity;
        final String sender;
        final String text;
        final boolean own;

        RoomPreview(SpaceData.Room room, int unread, long activity, String sender, String text, boolean own) {
            this.room = room;
            this.unread = unread;
            this.activity = activity;
            this.sender = sender;
            this.text = text;
            this.own = own;
        }
    }

    private static final SpaceSession.Tab[] TABS = {OVERVIEW, FEED, MATERIALS, INFO};
    private static final int[] TAB_LABELS = {R.string.spaces_overview, R.string.spaces_feed,
            R.string.spaces_materials, R.string.spaces_info};
    private static final int[] TAB_ICONS = {R.drawable.space_ui_home, R.drawable.space_ui_note,
            R.drawable.space_ui_folder, R.drawable.space_ui_info};
    private static final String[] MATERIAL_TYPES = {"all", "document", "checklist", "media", "link"};
    private static final int[] MATERIAL_LABELS = {R.string.spaces_all, R.string.spaces_document,
            R.string.spaces_checklist, R.string.spaces_media, R.string.spaces_link};
    private static final int[] MODE_LABELS = {R.string.spaces_visibility_all, R.string.spaces_visibility_selected,
            R.string.spaces_visibility_written, R.string.spaces_visibility_none};
    private static final int[] MODE_HINTS = {R.string.spaces_visibility_all_hint, R.string.spaces_visibility_selected_hint,
            R.string.spaces_visibility_written_hint, R.string.spaces_visibility_none_hint};
    private static final int TEXT = 0xffe8ecee;
    private static final int MUTED = 0xffa4acb1;
    private static final int PLUS = dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus;
    private static final int STAR = dev.enodia.spaces.ui.R.drawable.dashboard_icon_star;

    private final Context context;
    private final Activity activity;
    private final SpaceData data;
    private final SpaceSession session;
    private final Host host;
    private final Locale locale;
    private SpaceViews ui;

    SpaceFlow(Context context, Activity activity, SpaceData data, SpaceSession session, Host host) {
        this.context = context;
        this.activity = activity;
        this.data = data;
        this.session = session;
        this.host = host;
        locale = context.getResources().getConfiguration().getLocales().get(0);
    }

    View view(String spaceId) {
        if (spaceId == null || spaceId.isEmpty()) {
            ui = new SpaceViews(context, 0xff111315, 0xff99d6e8);
            return directory();
        }
        SpaceData.Space space = data.space(spaceId);
        ui = new SpaceViews(context, 0xff101214, space.accent, context.getResources().getFont(R.font.manrope));
        SpaceSession.Detail state = session.detail(space);
        return state.visibilityDraft != null ? visibility(space, state) : detail(space, state);
    }

    boolean back(String spaceId) {
        if (spaceId == null || spaceId.isEmpty()) {
            return false;
        }
        SpaceData.Space space = data.space(spaceId);
        if (!session.closeVisibility(space)) {
            SpaceSession.Detail state = session.detail(space);
            if (state.tab != PEOPLE) {
                return false;
            }
            state.tab = state.participantsReturnTab;
            if (!state.participantsOpenedFromHeader) {
                return false;
            }
        }
        host.render();
        return true;
    }

    private View directory() {
        SpaceViews.Screen screen = ui.directoryScreen(host.spaceCommunicationAppBar());
        View stories = host.spaceStories();
        if (stories != null) {
            ui.add(screen.body, stories, 0);
        }
        LinearLayout entries = ui.column();
        LinearLayout tools = ui.line();
        tools.setBackground(ui.glass(false));
        EditText search = ui.search(get(R.string.spaces_search), session.directoryQuery, query -> {
            session.directoryQuery = query;
            fillDirectory(entries);
        });
        ui.styleRoomSearch(search, context.getDrawable(R.drawable.space_ui_search));
        search.setBackgroundColor(Color.TRANSPARENT);
        tools.addView(search, new LinearLayout.LayoutParams(0, ui.dp(46), 1));
        boolean filtered = session.directoryFilter != SpaceSession.DirectoryFilter.ALL;
        View filter = ui.anchorButton(R.drawable.space_ui_sliders, get(R.string.spaces_directory_filter),
                filtered ? 0xff99d6e8 : MUTED, this::directoryFilterMenu);
        filter.setSelected(filtered);
        filter.setBackground(ui.glass(filtered));
        tools.addView(filter, new LinearLayout.LayoutParams(ui.dp(39), ui.dp(39)));
        View sort = ui.anchorButton(R.drawable.space_ui_list, get(R.string.spaces_sort), MUTED, this::sortMenu);
        sort.setBackgroundColor(Color.TRANSPARENT);
        tools.addView(sort, new LinearLayout.LayoutParams(ui.dp(39), ui.dp(39)));
        ui.add(screen.body, tools, 12);
        if (filtered) {
            LinearLayout filters = ui.chips(screen.body);
            int label = session.directoryFilter == SpaceSession.DirectoryFilter.OWNED
                    ? R.string.spaces_owned : R.string.spaces_member_spaces;
            ui.folderFilter(filters, get(label) + "  ×", true, () -> {
                session.directoryFilter = SpaceSession.DirectoryFilter.ALL;
                host.render();
            });
        }
        ui.add(screen.body, entries, 16);
        fillDirectory(entries);
        screen.rememberScroll(session.directoryScroll, value -> session.directoryScroll = value);
        return withDirectoryCreateAffordance(screen);
    }

    private View withDirectoryCreateAffordance(SpaceViews.Screen screen) {
        FrameLayout root = new FrameLayout(context);
        root.addView(screen.root, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout body = screen.body;
        body.setPadding(body.getPaddingLeft(), body.getPaddingTop(), body.getPaddingRight(),
                body.getPaddingBottom() + ui.dp(38));

        // The approved catalog displays this affordance with aria-disabled and no action.
        ImageButton create = new ImageButton(context);
        create.setContentDescription(get(R.string.spaces_create_space));
        create.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        create.setEnabled(false);
        create.setClickable(true);
        create.setImageResource(PLUS);
        create.setImageTintList(ColorStateList.valueOf(0xfff2f8fa));
        create.setScaleType(ImageView.ScaleType.FIT_CENTER);
        create.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff478b9f, 0xff377d91});
        background.setShape(GradientDrawable.OVAL);
        background.setStroke(ui.dp(1), 0x4099d6e8);
        create.setBackground(background);
        create.setElevation(ui.dp(3));

        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(
                ui.dp(40), ui.dp(40), Gravity.BOTTOM | Gravity.END);
        position.setMarginEnd(ui.dp(13));
        position.bottomMargin = ui.dp(13);
        root.addView(create, position);
        return root;
    }

    private void fillDirectory(LinearLayout entries) {
        entries.removeAllViews();
        List<SpaceData.Space> spaces = data.all();
        String query = normalize(session.directoryQuery);
        spaces.removeIf(space -> !matches(space.name + " " + space.description, query)
                || session.directoryFilter == SpaceSession.DirectoryFilter.OWNED && !space.owns()
                || session.directoryFilter == SpaceSession.DirectoryFilter.MEMBER
                    && (space.owns() || !session.isMember(space)));
        Collator collator = Collator.getInstance(locale);
        collator.setStrength(Collator.PRIMARY);
        Comparator<SpaceData.Space> byName = (first, second) -> collator.compare(first.name, second.name);
        if (session.directorySort == SpaceSession.DirectorySort.ACTIVITY) {
            spaces.sort(Comparator.comparingLong(SpaceData.Space::lastActivity).reversed().thenComparing(byName));
        } else {
            spaces.sort(session.directorySort == SpaceSession.DirectorySort.NAME_DESC ? byName.reversed() : byName);
        }
        List<SpaceData.Space> pins = new ArrayList<>();
        for (String id : session.pinned) {
            for (SpaceData.Space space : spaces) {
                if (space.id.equals(id)) {
                    pins.add(space);
                    break;
                }
            }
        }
        spaces.removeAll(pins);
        LinearLayout pinHeading = ui.line();
        pinHeading.addView(ui.directoryHeading(get(R.string.spaces_pinned), R.drawable.space_ui_pin),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView manage = ui.hubText(get(R.string.spaces_pin_manage), 11, 0xff99d6e8, 550);
        Drawable adjust = context.getDrawable(R.drawable.space_ui_sliders).mutate();
        adjust.setBounds(0, 0, ui.dp(12), ui.dp(12));
        adjust.setTint(0xff99d6e8);
        manage.setCompoundDrawablesRelative(adjust, null, null, null);
        manage.setCompoundDrawablePadding(ui.dp(4));
        manage.setGravity(Gravity.CENTER_VERTICAL);
        manage.setMinHeight(ui.dp(38));
        manage.setOnClickListener(this::managePins);
        pinHeading.addView(manage);
        entries.addView(pinHeading);
        if (!pins.isEmpty()) {
            HorizontalScrollView strip = new HorizontalScrollView(context);
            strip.setHorizontalScrollBarEnabled(false);
            strip.setClipToPadding(false);
            LinearLayout cards = ui.line();
            cards.setGravity(Gravity.TOP);
            int cardWidth = Math.min(245, context.getResources().getConfiguration().screenWidthDp - 30);
            for (SpaceData.Space space : pins) {
                LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(ui.dp(cardWidth), -2);
                position.setMarginEnd(ui.dp(8));
                cards.addView(directoryRow(space, true), position);
            }
            strip.addView(cards, new HorizontalScrollView.LayoutParams(-2, -2));
            ui.add(entries, strip, 3);
        } else if (query.isEmpty() && session.directoryFilter == SpaceSession.DirectoryFilter.ALL) {
            ui.add(entries, ui.emptyPins(get(R.string.spaces_pin_empty), get(R.string.spaces_pin_empty_hint),
                    R.drawable.space_ui_pin, PLUS, this::managePins), 2);
        } else {
            ui.add(entries, ui.hubText(get(R.string.spaces_pin_no_match), 12, MUTED, 450), 2);
        }
        directoryGroup(entries, R.string.spaces_owned, STAR, spaces, SpaceData.Space::owns);
        directoryGroup(entries, R.string.spaces_member_spaces, R.drawable.space_ui_users, spaces,
                space -> !space.owns() && session.isMember(space));
        directoryGroup(entries, R.string.spaces_short_label, R.drawable.space_ui_layers, spaces,
                space -> !session.isMember(space));
        if (spaces.isEmpty() && pins.isEmpty()) {
            ui.add(entries, ui.hubText(get(R.string.spaces_empty), 14, MUTED, 500), 18);
        }
    }

    private void directoryGroup(LinearLayout entries, int heading, int icon, List<SpaceData.Space> spaces,
                                java.util.function.Predicate<SpaceData.Space> include) {
        boolean first = true;
        for (SpaceData.Space space : spaces) {
            if (!include.test(space)) {
                continue;
            }
            if (first) {
                ui.add(entries, ui.directoryHeading(get(heading), icon), 18);
                first = false;
            }
            ui.add(entries, directoryRow(space, false), 7);
        }
    }

    private View directoryRow(SpaceData.Space space, boolean pinned) {
        int tint = space.owns() ? 0xffc7aa76 : "admin".equals(space.membership) ? space.accent : MUTED;
        View row = ui.directoryEntry(space.name, space.description, membership(space), tint,
                pinned ? "" : space.members, spaceLogo(space, space.logo), R.drawable.space_ui_users, R.drawable.space_ui_more,
                get(R.string.spaces_open_space) + ": " + space.name, get(R.string.spaces_menu) + ": " + space.name,
                () -> host.open("space:" + space.id), anchor -> directoryMenu(anchor, space));
        if (space.cardImage != null) {
            Drawable cover = new BitmapDrawable(context.getResources(), space.cardImage);
            cover.setAlpha(58);
            row.setBackground(new LayerDrawable(new Drawable[] {row.getBackground(), cover}));
            row.setClipToOutline(true);
            row.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), ui.dp(13));
                }
            });
        }
        return row;
    }

    private Drawable spaceLogo(SpaceData.Space space, String fallback) {
        return space.logoImage == null ? art(fallback) : new BitmapDrawable(context.getResources(), space.logoImage);
    }

    private void directoryFilterMenu(View anchor) {
        int[] labels = {R.string.spaces_short_label_all, R.string.spaces_owned, R.string.spaces_member_spaces};
        int[] icons = {R.drawable.space_ui_layers, STAR, R.drawable.space_ui_users};
        ConceptPopup.choose(context, anchor, get(R.string.spaces_directory_filter), translated(labels), icons, null,
                session.directoryFilter.ordinal(), pick -> {
                    session.directoryFilter = SpaceSession.DirectoryFilter.values()[pick];
                    host.render();
                });
    }

    private void managePins(View anchor) {
        List<SpaceData.Space> all = data.all();
        String[] names = new String[all.size()];
        int[] icons = new int[all.size()];
        boolean[] selected = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            SpaceData.Space space = all.get(i);
            names[i] = space.name;
            icons[i] = R.drawable.space_ui_pin;
            selected[i] = session.pinned.contains(space.id);
        }
        ConceptPopup.checklist(context, anchor, get(R.string.spaces_pinned), names, icons, selected,
                get(R.string.messaging_clear), get(R.string.spaces_visibility_save), pinned -> {
                    for (int i = 0; i < all.size(); i++) {
                        String id = all.get(i).id;
                        if (pinned[i]) {
                            session.pinned.add(id);
                        } else {
                            session.pinned.remove(id);
                        }
                    }
                    host.render();
                });
    }

    private void sortMenu(View anchor) {
        int[] labels = {R.string.spaces_sort_name, R.string.spaces_sort_desc, R.string.spaces_sort_activity};
        int[] icons = {R.drawable.space_ui_list, R.drawable.space_ui_list, R.drawable.space_ui_clock};
        ConceptPopup.choose(context, anchor, get(R.string.spaces_sort), translated(labels), icons, null,
                session.directorySort.ordinal(), pick -> {
                    session.directorySort = SpaceSession.DirectorySort.values()[pick];
                    host.render();
                });
    }

    private void directoryMenu(View anchor, SpaceData.Space space) {
        List<ConceptPopup.Action> actions = new ArrayList<>();
        boolean pinned = session.pinned.contains(space.id);
        actions.add(new ConceptPopup.Action(get(pinned ? R.string.spaces_unpin : R.string.spaces_pin),
                R.drawable.space_ui_pin, () -> {
                    togglePin(space);
                    host.render();
                }));
        if (session.isMember(space)) {
            actions.add(new ConceptPopup.Action(get(R.string.spaces_visibility), R.drawable.space_ui_list, () -> {
                session.editVisibility(space);
                host.open("space:" + space.id);
            }));
        }
        if (session.isMember(space)) {
            actions.add(new ConceptPopup.Action(get(R.string.spaces_edit_assistants),
                    dev.enodia.spaces.ui.R.drawable.dashboard_icon_sparkle, () -> openSpaceAssistants(anchor, space)));
        }
        if (session.canManage(space)) {
            addSpaceEditingActions(actions, space, R.string.spaces_edit_appearance_color, true);
        }
        ConceptPopup.actionMenu(context, anchor, space.name, actions);
    }

    private void openSpaceAssistants(View anchor, SpaceData.Space space) {
        if (space.hasAssistant && session.isMember(space)) {
            host.open("assistant:space:" + space.id);
        } else {
            ConceptPopup.information(context, anchor, get(R.string.spaces_edit_assistants),
                    get(R.string.spaces_no_assistants), dev.enodia.spaces.ui.R.drawable.dashboard_icon_sparkle,
                    0xff282b41, 0xff1b2434, get(R.string.close));
        }
    }

    private void addSpaceEditingActions(List<ConceptPopup.Action> actions, SpaceData.Space space,
                                        int appearanceLabel, boolean groupStart) {
        SpaceEditSheet editor = new SpaceEditSheet(context, space, session, host::render);
        actions.add(new ConceptPopup.Action(get(appearanceLabel), null, R.drawable.space_ui_sliders,
                groupStart, editor::appearance));
        actions.add(new ConceptPopup.Action(get(R.string.spaces_edit_card), R.drawable.cocoon_box,
                () -> editor.card(host::pickSpaceArtwork)));
        actions.add(new ConceptPopup.Action(get(R.string.spaces_settings), R.drawable.cocoon_settings,
                editor::settings));
    }

    private void togglePin(SpaceData.Space space) {
        if (!session.pinned.remove(space.id)) {
            session.pinned.add(space.id);
        }
    }

    private View detail(SpaceData.Space space, SpaceSession.Detail state) {
        SpaceViews.Screen screen = ui.anchoredHubScreen(get(R.string.spaces_space), get(R.string.spaces_back), host::back,
                get(R.string.spaces_telegram_menu), anchor -> host.showHomeMenu("space", anchor),
                R.drawable.space_ui_telegram, R.drawable.space_ui_more);
        addIdentity(screen.body, space);
        LinearLayout tabs = ui.tabStrip(screen.body);
        SpaceSession.Tab selected = state.tab == CONVERSATIONS || state.tab == PEOPLE ? OVERVIEW : state.tab;
        for (int i = 0; i < TABS.length; i++) {
            SpaceSession.Tab tab = TABS[i];
            ui.tab(tabs, TAB_ICONS[i], get(TAB_LABELS[i]), tab == selected, () -> select(state, tab));
        }
        switch (state.tab) {
            case CONVERSATIONS:
            case OVERVIEW:
                View gifts = host.gifts(space.id);
                if (gifts != null) {
                    ui.add(screen.body, gifts, 17);
                }
                showRooms(screen.body, space, state);
                break;
            case FEED:
                showFeed(screen.body, space);
                break;
            case MATERIALS:
                showMaterials(screen.body, space, state);
                break;
            case INFO:
                showInfo(screen.body, space, state);
                break;
            case PEOPLE:
                showPeople(screen.body, space, state);
                break;
        }
        SpaceSession.Tab tab = state.tab;
        screen.rememberScroll(state.scroll.getOrDefault(tab, 0), value -> state.scroll.put(tab, value));
        if (tab == FEED && session.canManage(space)) {
            return withFeedComposeAction(screen, space);
        }
        return screen.root;
    }

    private View withFeedComposeAction(SpaceViews.Screen screen, SpaceData.Space space) {
        FrameLayout root = new FrameLayout(context);
        root.addView(screen.root, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout body = screen.body;
        body.setPadding(body.getPaddingLeft(), body.getPaddingTop(), body.getPaddingRight(),
                body.getPaddingBottom() + ui.dp(68));

        View compose = ui.iconButton(dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                get(R.string.spaces_create_post), Color.WHITE, () -> openComposer(space));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(space.strongAccent);
        compose.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff), circle, null));
        compose.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14));
        FrameLayout.LayoutParams position = new FrameLayout.LayoutParams(ui.dp(56), ui.dp(56),
                Gravity.BOTTOM | Gravity.END);
        position.setMarginEnd(ui.dp(14));
        position.bottomMargin = ui.dp(14);
        root.addView(compose, position);
        return root;
    }

    private void addIdentity(LinearLayout parent, SpaceData.Space space) {
        SpaceSession.Detail state = session.detail(space);
        LinearLayout card = ui.hero(space.headerPattern ? context.getDrawable(R.drawable.space_ui_contours) : null);
        LinearLayout row = ui.line();
        row.setGravity(Gravity.TOP);
        row.setBaselineAligned(false);
        row.setClipChildren(false);
        IdentityPresentation identity = host.spaceIdentity(space.id);
        Drawable logo = spaceLogo(space, identity == null ? space.logo : identity.photo);
        Drawable avatarGift = identity == null ? null : art(identity.avatarGift);
        Drawable nameGift = identity == null ? null : art(identity.nameGift);
        int screenWidth = context.getResources().getConfiguration().screenWidthDp;
        int cardWidth = screenWidth - 26;
        // The approved Android recording renders the web prototype at 70% zoom.
        int referenceWidth = Math.round(cardWidth / .7f);
        int markSize = referenceWidth <= 310 ? 56 : referenceWidth <= 400 ? 67 : 101;
        int headingSize = referenceWidth <= 310 ? 15 : referenceWidth <= 400 ? 17 : 20;
        LinearLayout.LayoutParams mark = new LinearLayout.LayoutParams(ui.dp(markSize), -1);
        mark.setMarginEnd(ui.dp(9));
        row.addView(ui.heroMark(space.name, logo, avatarGift, markSize), mark);

        LinearLayout copy = ui.column();
        LinearLayout heading = ui.line();
        heading.setGravity(Gravity.TOP);
        heading.addView(ui.heroName(space.name, nameGift, headingSize), new LinearLayout.LayoutParams(0, -2, 1));
        if (session.isMember(space)) {
            View overflow = ui.anchorButton(R.drawable.space_ui_more, get(R.string.spaces_menu), TEXT,
                    anchor -> detailMenu(anchor, space));
            overflow.setPadding(ui.dp(7), ui.dp(5), ui.dp(7), ui.dp(5));
            overflow.setBackgroundColor(Color.TRANSPARENT);
            LinearLayout.LayoutParams overflowSize = new LinearLayout.LayoutParams(ui.dp(25), ui.dp(27));
            overflowSize.setMarginEnd(ui.dp(-8));
            heading.addView(overflow, overflowSize);
        }
        copy.addView(heading);
        ui.add(copy, ui.heroCaption(space.description), 4);
        addIdentityMeta(copy, space, state, cardWidth - 26 - markSize - 9);
        View brand = host.brandGifts(space.id);
        if (brand != null) {
            LinearLayout.LayoutParams collection = new LinearLayout.LayoutParams(-2, -2);
            collection.topMargin = ui.dp(5);
            copy.addView(brand, collection);
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        addSpaceActions(card, space, state);
        ui.add(parent, card, 0);
    }

    private void addIdentityMeta(LinearLayout copy, SpaceData.Space space, SpaceSession.Detail state, int width) {
        ParticipantProfile participant = session.isMember(space) ? host.participantProfile(space.roleId) : null;
        boolean hasPersona = participant != null && !"personal".equals(participant.id);
        boolean showRole = session.canManage(space);
        LinearLayout summary = ui.line();
        summary.setBaselineAligned(false);
        if (showRole) {
            String role = get(participantRole(space));
            View label = hasPersona ? ui.roleTag(role, MUTED)
                    : ui.hubText(get(R.string.spaces_your_role, role), 10, MUTED, 500);
            summary.addView(label, new LinearLayout.LayoutParams(-2, -2));
            addIdentityDivider(summary);
        }
        View members = ui.meta(R.drawable.space_ui_users, space.members, get(R.string.spaces_people_count, space.members),
                16, space.accent, () -> select(state, PEOPLE));
        members.setMinimumHeight(ui.dp(26));
        members.setPadding(ui.dp(2), 0, ui.dp(3), 0);
        members.setSelected(state.tab == PEOPLE);
        summary.addView(members, new LinearLayout.LayoutParams(-2, -2));

        if (hasPersona) {
            String persona = get(R.string.spaces_profile, participant.identity.name);
            View identity = ui.meta(R.drawable.space_ui_user, persona, persona, 13, space.accent,
                    () -> host.open("profile:" + participant.id));
            identity.setMinimumHeight(ui.dp(26));
            identity.setPadding(ui.dp(2), 0, ui.dp(3), 0);
            int unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            identity.measure(unspecified, unspecified);
            summary.measure(unspecified, unspecified);
            int gap = showRole ? ui.dp(10) : ui.dp(1) + 2 * ui.dp(8);
            if (identity.getMeasuredWidth() + summary.getMeasuredWidth() + gap <= ui.dp(Math.max(1, width))) {
                LinearLayout row = ui.line();
                row.setBaselineAligned(false);
                LinearLayout.LayoutParams identitySize = new LinearLayout.LayoutParams(-2, -2);
                if (showRole) {
                    identitySize.setMarginEnd(gap);
                }
                row.addView(identity, identitySize);
                if (!showRole) {
                    addIdentityDivider(row);
                }
                row.addView(summary, new LinearLayout.LayoutParams(-2, -2));
                ui.add(copy, row, 6);
                return;
            }
            ui.add(copy, identity, 6);
            ui.add(copy, summary, 0);
            return;
        }
        ui.add(copy, summary, 6);
    }

    private void addIdentityDivider(LinearLayout row) {
        View divider = new View(context);
        divider.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        divider.setBackgroundColor(0x35e8ecf0);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(ui.dp(1), ui.dp(16));
        size.setMarginStart(ui.dp(8));
        size.setMarginEnd(ui.dp(8));
        row.addView(divider, size);
    }

    private void addSpaceActions(LinearLayout card, SpaceData.Space space, SpaceSession.Detail state) {
        LinearLayout actions = ui.line();
        actions.setBaselineAligned(false);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        if (session.isMember(space)) {
            if (!space.contactId.isEmpty()) {
                addCommunicationAction(actions, R.drawable.space_ui_chat, R.string.spaces_contact, space,
                        () -> host.open(space.contactIsSelf ? "profile:personal" : "chat:" + space.contactId));
            }
            if (space.hasAssistant) {
                addCommunicationAction(actions, R.drawable.space_ui_bot, R.string.spaces_assistant, space,
                        () -> host.open("assistant:space:" + space.id));
            }
        } else {
            int label = state.requested ? R.string.spaces_requested
                    : space.isPublic ? R.string.spaces_join : R.string.spaces_request;
            int icon = state.requested ? R.drawable.space_ui_clock : space.isPublic ? PLUS : R.drawable.space_ui_lock;
            View join = ui.control(icon, get(label), 0, state.requested ? MUTED : Color.WHITE,
                    state.requested ? ui.membershipFill() : space.strongAccent, false, state.requested ? null : () -> {
                        session.joinOrRequest(space);
                        host.render();
                    });
            actions.addView(join, new LinearLayout.LayoutParams(0, -2, 1));
        }
        View share = ui.iconButton(R.drawable.space_ui_share, get(R.string.spaces_share), TEXT,
                () -> host.shareSpace(space.id));
        share.setPadding(ui.dp(13), ui.dp(13), ui.dp(13), ui.dp(13));
        LinearLayout.LayoutParams shareSize = new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44));
        if (actions.getChildCount() > 0) {
            shareSize.setMarginStart(ui.dp(8));
        }
        actions.addView(share, shareSize);
        ui.add(card, actions, 7);
    }

    private void addCommunicationAction(LinearLayout actions, int icon, int label, SpaceData.Space space,
                                        Runnable action) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -1, 1);
        if (actions.getChildCount() > 0) {
            size.setMarginStart(ui.dp(8));
        }
        actions.addView(ui.communication(icon, get(label), space.strongAccent, action), size);
    }

    private void select(SpaceSession.Detail state, SpaceSession.Tab tab) {
        if (tab == PEOPLE && state.tab != PEOPLE) {
            state.participantsReturnTab = state.tab;
            state.participantsOpenedFromHeader = true;
        }
        state.tab = tab;
        host.render();
    }

    private void detailMenu(View anchor, SpaceData.Space space) {
        List<ConceptPopup.Action> actions = new ArrayList<>();
        if (session.canManage(space)) {
            actions.add(new ConceptPopup.Action(get(R.string.compose_create), R.drawable.space_ui_edit,
                    () -> openComposer(space)));
            addSpaceEditingActions(actions, space, R.string.spaces_edit_appearance, true);
            actions.add(new ConceptPopup.Action(get(R.string.spaces_manage_info), R.drawable.space_ui_info,
                    () -> editInfo(anchor, space)));
        }
        if (session.isMember(space)) {
            actions.add(new ConceptPopup.Action(get(R.string.spaces_visibility), null, R.drawable.space_ui_list,
                    !actions.isEmpty(), () -> {
                        session.editVisibility(space);
                        host.render();
                    }));
            if (!space.owns()) {
                actions.add(new ConceptPopup.Action(get(R.string.spaces_leave), null, R.drawable.space_ui_exit,
                        true, () -> {
                            session.leave(space);
                            host.render();
                        }));
            }
        }
        ConceptPopup.actionMenu(context, anchor, space.name, actions);
    }

    private void openComposer(SpaceData.Space space) {
        host.open("compose-publication:" + space.id);
    }

    private void editInfo(View anchor, SpaceData.Space space) {
        SpaceSession.Detail state = session.detail(space);
        String[] blocks = {"about", "information", "links"};
        int[] labels = {R.string.spaces_about, R.string.spaces_information, R.string.spaces_link};
        int[] icons = {R.drawable.space_ui_note, R.drawable.space_ui_info, R.drawable.space_ui_file};
        boolean[] visible = new boolean[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            visible[i] = !blockHidden(space, state, blocks[i]);
        }
        ConceptPopup.checklist(context, anchor, get(R.string.spaces_manage_info), translated(labels), icons,
                visible, null, get(R.string.spaces_visibility_save), selected -> {
                    for (int i = 0; i < blocks.length; i++) {
                        state.hiddenBlocks.put(blocks[i], !selected[i]);
                    }
                    host.render();
                });
    }

    Dialog sharePreview(String spaceId) {
        SpaceData.Space space = data.findSpace(spaceId);
        if (space == null) {
            return null;
        }
        String url = "https://tg.enodia.ru/?space=" + Uri.encode(space.id);
        return DemoSharePreview.create(context, R.string.spaces_share, space.accent,
                () -> copyLink(space.name, url));
    }

    private void showRooms(LinearLayout parent, SpaceData.Space space, SpaceSession.Detail state) {
        if (!canReadContent(space)) {
            ui.add(parent, ui.caption(get(R.string.spaces_locked)), 9);
            return;
        }
        LinearLayout results = ui.column();
        LinearLayout tools = ui.line();
        EditText search = ui.search(get(R.string.spaces_room_search), state.roomQuery, text -> {
            state.roomQuery = text;
            fillRooms(results, space, state);
        });
        ui.styleRoomSearch(search, context.getDrawable(R.drawable.space_ui_search));
        tools.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
        View layout = ui.anchorButton(state.groupedRooms ? R.drawable.space_ui_layers : R.drawable.space_ui_list,
                get(R.string.spaces_room_view), TEXT, anchor -> roomViewMenu(anchor, state));
        boolean isFiltered = state.onlyUnread || !"all".equals(state.roomSection);
        List<String> ids = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        ids.add("all");
        labels.add(get(R.string.spaces_all));
        for (SpaceData.Folder folder : space.folders) {
            if (folder.parentId.isEmpty() && hasReadableRoom(space, folder.id)) {
                ids.add(folder.id);
                labels.add(folder.name);
            }
        }
        if (!space.folders.isEmpty() && hasReadableRoom(space, "unfiled")) {
            ids.add("unfiled");
            labels.add(get(R.string.spaces_unfiled));
        }
        View filter = ui.anchorButton(R.drawable.space_ui_sliders, get(R.string.spaces_room_filters),
                isFiltered ? space.accent : TEXT, anchor -> roomFilterMenu(anchor, state, ids, labels));
        filter.setSelected(isFiltered);
        filter.setBackground(ui.glass(isFiltered));
        for (View tool : new View[]{layout, filter}) {
            tool.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(ui.dp(42), ui.dp(42));
            size.setMarginStart(ui.dp(8));
            tools.addView(tool, size);
        }
        ui.add(parent, tools, 16);
        LinearLayout controls = ui.chips(parent);
        for (int i = 0; i < ids.size(); i++) {
            folderChip(controls, state, ids.get(i), labels.get(i));
        }
        ui.add(parent, results, 3);
        fillRooms(results, space, state);
    }

    private void roomViewMenu(View anchor, SpaceSession.Detail state) {
        String[] labels = translated(new int[] {R.string.spaces_recent, R.string.spaces_grouped});
        int[] icons = {R.drawable.space_ui_list, R.drawable.space_ui_layers};
        ConceptPopup.choose(context, anchor, get(R.string.spaces_room_view), labels, icons, null,
                state.groupedRooms ? 1 : 0, index -> {
                    state.groupedRooms = index == 1;
                    host.render();
                });
    }

    private void roomFilterMenu(View anchor, SpaceSession.Detail state, List<String> ids, List<String> sections) {
        String[] labels = new String[sections.size() + 1];
        int[] icons = new int[labels.length];
        boolean[] selected = new boolean[labels.length];
        labels[0] = get(R.string.spaces_unread);
        icons[0] = R.drawable.space_ui_chat;
        selected[0] = state.onlyUnread;
        labels[1] = get(R.string.spaces_all_sections);
        icons[1] = R.drawable.space_ui_folder;
        for (int i = 1; i < sections.size(); i++) {
            labels[i + 1] = sections.get(i);
            icons[i + 1] = R.drawable.space_ui_folder;
        }
        int section = ids.indexOf(state.roomSection);
        if (section >= 0) {
            selected[section + 1] = true;
        }
        ConceptPopup.options(context, anchor, get(R.string.spaces_room_filters), labels, icons, null,
                selected, index -> {
                    if (index == 0) {
                        state.onlyUnread = !state.onlyUnread;
                    } else {
                        state.roomSection = ids.get(index - 1);
                    }
                    host.render();
                });
    }

    private void folderChip(LinearLayout controls, SpaceSession.Detail state, String id, String label) {
        ui.folderFilter(controls, label, state.roomSection.equals(id), () -> {
            state.roomSection = id;
            host.render();
        });
    }

    private boolean hasReadableRoom(SpaceData.Space space, String section) {
        for (SpaceData.Room room : space.rooms) {
            if (session.canRead(space, room) && inSection(space, room, section)) {
                return true;
            }
        }
        return false;
    }

    private boolean inSection(SpaceData.Space space, SpaceData.Room room, String section) {
        if ("all".equals(section)) {
            return true;
        }
        if ("unfiled".equals(section)) {
            return room.folderIds.isEmpty();
        }
        for (String id : room.folderIds) {
            if (id.equals(section)) {
                return true;
            }
            for (SpaceData.Folder folder : space.folders) {
                if (id.equals(folder.id) && section.equals(folder.parentId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void fillRooms(LinearLayout results, SpaceData.Space space, SpaceSession.Detail state) {
        results.removeAllViews();
        String query = normalize(state.roomQuery);
        boolean hasSection = !"all".equals(state.roomSection);
        boolean hasFilter = state.onlyUnread || hasSection;
        List<RoomPreview> rooms = new ArrayList<>();
        for (SpaceData.Room room : space.rooms) {
            if (!session.canRead(space, room)) {
                continue;
            }
            RoomPreview preview = host.roomPreview(space, room);
            boolean unreadMatch = state.onlyUnread && preview.unread > 0;
            boolean sectionMatch = hasSection && inSection(space, room, state.roomSection);
            String sender = preview.own ? get(R.string.spaces_you) : preview.sender;
            if ((!hasFilter || unreadMatch || sectionMatch)
                    && matches(room.name + " " + sender + " " + preview.text, query)) {
                rooms.add(preview);
            }
        }
        if (rooms.isEmpty()) {
            LinearLayout empty = ui.column();
            empty.setPadding(ui.dp(10), ui.dp(12), ui.dp(10), ui.dp(16));
            if (query.isEmpty() && state.onlyUnread && !hasSection) {
                ui.add(empty, ui.section(get(R.string.spaces_room_all_read)), 0);
                ui.add(empty, ui.caption(get(R.string.spaces_room_all_read_hint)), 4);
            } else {
                ui.add(empty, ui.caption(get(query.isEmpty() ? R.string.spaces_room_empty : R.string.spaces_empty)), 0);
            }
            ui.add(results, empty, 4);
            return;
        }
        rooms.sort(Comparator.comparingLong((RoomPreview preview) -> preview.activity).reversed());
        if (!state.groupedRooms) {
            roomGroup(results, space, rooms, null, state);
            return;
        }
        List<RoomPreview> unfiled = new ArrayList<>();
        for (RoomPreview preview : rooms) {
            if (preview.room.folderIds.isEmpty()) {
                unfiled.add(preview);
            }
        }
        roomGroup(results, space, unfiled, null, state);
        for (SpaceData.Folder folder : space.folders) {
            List<RoomPreview> section = new ArrayList<>();
            for (RoomPreview preview : rooms) {
                if (preview.room.folderIds.contains(folder.id)) {
                    section.add(preview);
                }
            }
            roomGroup(results, space, section, folder, state);
        }
    }

    private void roomGroup(LinearLayout results, SpaceData.Space space, List<RoomPreview> rooms,
                           SpaceData.Folder folder, SpaceSession.Detail state) {
        if (rooms.isEmpty()) {
            return;
        }
        LinearLayout card = ui.roomPanel(folder != null);
        boolean expanded = folder == null || !state.roomQuery.isEmpty()
                || state.expanded.getOrDefault(folder.id, !folder.collapsed);
        if (folder != null) {
            LinearLayout heading = ui.line();
            TextView toggle = ui.hubText(folder.name, 16, TEXT, 650);
            toggle.setOnClickListener(view -> {
                state.expanded.put(folder.id, !expanded);
                fillRooms(results, space, state);
            });
            toggle.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            toggle.setMinimumHeight(ui.dp(40));
            toggle.setPadding(ui.dp(1), ui.dp(3), ui.dp(7), ui.dp(3));
            toggle.setFocusable(true);
            Drawable arrow = context.getDrawable(expanded ? R.drawable.space_ui_down : R.drawable.space_ui_arrow);
            arrow.setTint(MUTED);
            arrow.setBounds(0, 0, ui.dp(14), ui.dp(14));
            toggle.setCompoundDrawablesRelative(null, null, arrow, null);
            toggle.setSelected(expanded);
            heading.addView(toggle, new LinearLayout.LayoutParams(0, -2, 1));
            if (session.isMember(space)) {
                View menu = ui.anchorButton(R.drawable.space_ui_more, get(R.string.spaces_folder_menu, folder.name), TEXT,
                        anchor -> folderMenu(anchor, space, folder, state));
                menu.setBackgroundColor(Color.TRANSPARENT);
                heading.addView(menu, new LinearLayout.LayoutParams(ui.dp(34), ui.dp(38)));
            }
            card.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        }
        if (expanded) {
            int index = 0;
            for (RoomPreview preview : rooms) {
                SpaceData.Room room = preview.room;
                int unread = session.isFollowed(space, room) ? preview.unread : 0;
                boolean channel = "channel".equals(room.kind);
                Drawable kind = context.getDrawable(channel ? R.drawable.space_ui_broadcast : R.drawable.space_ui_users);
                Drawable mark = room.icon.isEmpty() ? null : art("space_ui_" + room.icon);
                View row = ui.roomRow(room.name, roomSummary(preview), unread,
                        mark == null ? kind.getConstantState().newDrawable().mutate() : mark,
                        kind, context.getDrawable(R.drawable.space_ui_arrow), () -> host.open("chat:" + room.id));
                if (unread > 0) {
                    row.setContentDescription(room.name + ", " + get(R.string.spaces_unread_count, unread));
                }
                if (index++ > 0) {
                    card.addView(ui.rule(46));
                }
                card.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
        }
        ui.add(results, card, folder == null ? 7 : 14);
    }

    private void folderMenu(View anchor, SpaceData.Space space, SpaceData.Folder folder, SpaceSession.Detail state) {
        String[] labels = {get(R.string.spaces_view_section), get(R.string.spaces_visibility)};
        int[] icons = {R.drawable.space_ui_folder, R.drawable.space_ui_list};
        ConceptPopup.choose(context, anchor, folder.name, labels, icons, null, -1, index -> {
            if (index == 0) {
                state.roomSection = folder.id;
                state.expanded.put(folder.id, true);
            } else {
                session.editVisibility(space);
                state.visibilityQuery = folder.name;
            }
            host.render();
        });
    }

    private String roomSummary(RoomPreview preview) {
        if (!"group".equals(preview.room.kind) || preview.text.isEmpty()) {
            return preview.text;
        }
        if (preview.own) {
            return get(R.string.messaging_own_preview, preview.text);
        }
        String sender = preview.sender.trim();
        if (sender.isEmpty()) {
            return preview.text;
        }
        int separator = sender.indexOf(' ');
        String firstName = separator < 0 ? sender : sender.substring(0, separator);
        return firstName + ": " + preview.text;
    }

    private View visibility(SpaceData.Space space, SpaceSession.Detail state) {
        SpaceViews.Screen screen = ui.visibilityScreen(get(R.string.spaces_visibility_page), get(R.string.spaces_back),
                R.drawable.identity_ic_back, () -> back(space.id));
        TextView heading = ui.hubText(get(R.string.spaces_visibility_heading), 16, TEXT, 600);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            heading.setAccessibilityHeading(true);
        }
        ui.add(screen.body, heading, 4);
        TextView caption = ui.hubText(get(R.string.spaces_visibility_caption), 11, MUTED, 450);
        caption.setLineSpacing(ui.dp(2), 1f);
        ui.add(screen.body, caption, 5);
        SpaceSession.Choice draft = state.visibilityDraft;
        LinearLayout modes = ui.visibilityPanel();
        ui.add(screen.body, modes, 13);
        for (SpaceSession.Mode mode : SpaceSession.Mode.values()) {
            int index = mode.ordinal();
            modes.addView(ui.visibilityMode(get(MODE_LABELS[index]), get(MODE_HINTS[index]), mode == draft.mode, () -> {
                draft.mode = mode;
                host.render();
            }));
        }
        if (draft.mode == SpaceSession.Mode.SELECTED) {
            LinearLayout rows = ui.visibilityPanel();
            LinearLayout selection = ui.line();
            selection.addView(ui.hubText(get(R.string.spaces_visibility_select), 13, TEXT, 600),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            Button selectAll = ui.button(get(R.string.spaces_visibility_select_all), () -> {
                for (SpaceData.Room room : space.rooms) {
                    if (session.canRead(space, room)) {
                        draft.selected.add(room.id);
                    }
                }
                fillVisibilityRows(rows, space, state);
            });
            selectAll.setTextSize(11);
            selectAll.setMinHeight(ui.dp(42));
            selection.addView(selectAll, new LinearLayout.LayoutParams(-2, -2));
            ui.add(screen.body, selection, 6);
            EditText search = ui.search(get(R.string.spaces_visibility_search), state.visibilityQuery, text -> {
                state.visibilityQuery = text;
                fillVisibilityRows(rows, space, state);
            });
            ui.styleRoomSearch(search, context.getDrawable(R.drawable.space_ui_search));
            ui.add(screen.body, search, 3);
            ui.add(screen.body, rows, 8);
            fillVisibilityRows(rows, space, state);
        }
        View save = ui.control(0, get(R.string.spaces_visibility_save), 0, 0xff111315, space.accent,
                false, () -> {
                    session.saveVisibility(space);
                    host.render();
                });
        ui.add(screen.body, save, 12);
        screen.rememberScroll(state.visibilityScroll, position -> state.visibilityScroll = position);
        return screen.root;
    }

    private void fillVisibilityRows(LinearLayout rows, SpaceData.Space space, SpaceSession.Detail state) {
        rows.removeAllViews();
        String query = normalize(state.visibilityQuery);
        SpaceSession.Choice draft = state.visibilityDraft;
        for (SpaceData.Room room : space.rooms) {
            String section = space.section(room);
            if (section.isEmpty()) {
                section = get(R.string.spaces_unfiled);
            }
            if (!session.canRead(space, room) || !matches(room.name + " " + section, query)) {
                continue;
            }
            int kind = "channel".equals(room.kind) ? R.drawable.space_ui_broadcast : R.drawable.space_ui_users;
            Drawable mark = room.icon.isEmpty() ? null : art("space_ui_" + room.icon);
            View item = ui.visibilityRoom(room.name, section, mark == null ? context.getDrawable(kind) : mark,
                    context.getDrawable(kind), draft.selected.contains(room.id), checked -> {
                        if (checked) {
                            draft.selected.add(room.id);
                        } else {
                            draft.selected.remove(room.id);
                        }
                    });
            rows.addView(item);
        }
        if (rows.getChildCount() == 0) {
            TextView empty = ui.hubText(get(R.string.spaces_empty), 11, MUTED, 450);
            empty.setPadding(ui.dp(4), ui.dp(5), ui.dp(4), ui.dp(8));
            ui.add(rows, empty, 0);
        }
    }

    private void showFeed(LinearLayout parent, SpaceData.Space space) {
        if (!canReadContent(space)) {
            ui.add(parent, ui.caption(get(R.string.spaces_locked)), 14);
            return;
        }
        boolean found = false;
        for (String postId : host.authoredSpacePosts(space.id)) {
            View publication = host.publicationCard(postId);
            if (publication != null) {
                ui.add(parent, publication, 12);
                found = true;
            }
        }
        for (SpaceData.Post post : space.posts) {
            if (post.membersOnly && !session.isMember(space)) {
                continue;
            }
            found = true;
            View shared = host.publicationCard(post.id);
            if (shared != null) {
                ui.add(parent, shared, 12);
                continue;
            }
            LinearLayout card = ui.card();
            card.addView(ui.caption(post.format.isEmpty() ? post.time
                    : post.time.isEmpty() ? post.format : post.format + " · " + post.time));
            ui.add(card, ui.section(post.title.isEmpty() ? space.name : post.title), 6);
            Drawable cover = art(post.cover);
            Runnable open = () -> showPost(post);
            if (cover != null) {
                ui.cover(card, cover, post.title, open);
            }
            android.widget.TextView excerpt = ui.caption(post.text);
            excerpt.setMaxLines(4);
            excerpt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            ui.add(card, excerpt, 8);
            card.setFocusable(true);
            card.setOnClickListener(view -> open.run());
            View actions = host.publicationActions(post.id);
            if (actions != null) {
                ui.add(card, actions, 6);
            }
            ui.add(parent, card, 12);
        }
        if (!found) {
            ui.add(parent, ui.caption(get(R.string.spaces_no_posts)), 14);
        }
    }

    private void showPost(SpaceData.Post post) {
        if (!host.openPost(post.id)) {
            dialog().setTitle(post.title).setMessage(post.text)
                    .setPositiveButton(get(android.R.string.ok), null).show();
        }
    }

    private boolean canReadContent(SpaceData.Space space) {
        return space.isPublic || session.isMember(space);
    }

    private void showMaterials(LinearLayout parent, SpaceData.Space space, SpaceSession.Detail state) {
        ui.add(parent, ui.hubText(get(R.string.spaces_materials), 16, TEXT, 650), 17);
        if (!canReadContent(space)) {
            ui.add(parent, ui.caption(get(R.string.spaces_locked)), 10);
            return;
        }
        LinearLayout chips = ui.chips(parent);
        for (int i = 0; i < MATERIAL_TYPES.length; i++) {
            String kind = MATERIAL_TYPES[i];
            ui.folderFilter(chips, get(MATERIAL_LABELS[i]), kind.equals(state.materialKind), () -> {
                state.materialKind = kind;
                host.render();
            });
        }
        boolean found = false;
        for (int i = 1; i < MATERIAL_TYPES.length; i++) {
            String kind = MATERIAL_TYPES[i];
            if (!"all".equals(state.materialKind) && !kind.equals(state.materialKind)) {
                continue;
            }
            LinearLayout card = ui.roomPanel(false);
            if ("media".equals(kind)) {
                for (String uri : space.media) {
                    Drawable drawable = art(uri);
                    if (drawable != null) {
                        ui.cover(card, drawable, get(R.string.spaces_media_title), () -> showImage(uri));
                    }
                }
            }
            for (SpaceData.Material material : space.materials) {
                if (kind.equals(material.kind)) {
                    String detail = "checklist".equals(kind)
                            ? context.getResources().getQuantityString(R.plurals.spaces_material_items,
                                    material.items.size(), material.items.size())
                            : get("document".equals(kind) ? R.string.spaces_document_item : MATERIAL_LABELS[i]);
                    int icon = "checklist".equals(kind) ? R.drawable.space_ui_check : R.drawable.space_ui_file;
                    if (card.getChildCount() > 0) {
                        card.addView(ui.rule(46));
                    }
                    card.addView(ui.roomRow(material.title, detail, 0, context.getDrawable(icon), null,
                            context.getDrawable(R.drawable.space_ui_arrow), () -> showMaterial(space, state, material)));
                }
            }
            if (card.getChildCount() > 0) {
                found = true;
                if ("all".equals(state.materialKind)) {
                    ui.add(parent, ui.hubText(get(MATERIAL_LABELS[i]), 15, TEXT, 650), 12);
                }
                ui.add(parent, card, 8);
            }
        }
        if (!found) {
            ui.add(parent, ui.caption(get(R.string.spaces_no_materials)), 12);
        }
    }

    boolean openMaterial(String spaceId, String materialId) {
        SpaceData.Space space = data.space(spaceId);
        if (!canReadContent(space)) {
            return false;
        }
        for (SpaceData.Material material : space.materials) {
            if (material.id.equals(materialId)) {
                showMaterial(space, session.detail(space), material);
                return true;
            }
        }
        return false;
    }

    private void showMaterial(SpaceData.Space space, SpaceSession.Detail state, SpaceData.Material material) {
        AlertDialog.Builder dialog = dialog().setTitle(material.title)
                .setPositiveButton(get(android.R.string.ok), null);
        if (material.items.isEmpty()) {
            dialog.setMessage(material.content).show();
            return;
        }
        String[] titles = new String[material.items.size()];
        boolean[] checks = new boolean[material.items.size()];
        for (int i = 0; i < titles.length; i++) {
            SpaceData.ChecklistItem item = material.items.get(i);
            titles[i] = item.text;
            checks[i] = state.checklist.getOrDefault(material.id + ":" + i, item.done);
        }
        dialog.setMultiChoiceItems(titles, checks, (popup, index, checked) -> {
            if (session.isMember(space)) {
                state.checklist.put(material.id + ":" + index, checked);
            } else {
                ((AlertDialog) popup).getListView().setItemChecked(index, checks[index]);
            }
        }).show();
    }

    private void showImage(String key) {
        Drawable drawable = art(key);
        if (drawable != null) {
            LinearLayout panel = ui.column();
            ui.cover(panel, drawable, get(R.string.spaces_media_title), null);
            dialog().setTitle(get(R.string.spaces_media_title)).setView(panel)
                    .setPositiveButton(get(android.R.string.ok), null).show();
        }
    }

    private void showInfo(LinearLayout parent, SpaceData.Space space, SpaceSession.Detail state) {
        if (!blockHidden(space, state, "about") && !space.about.isEmpty()) {
            LinearLayout card = sectionCard(get(R.string.spaces_about));
            TextView text = ui.hubText(space.about, 12, MUTED, 500);
            text.setLineSpacing(ui.dp(2), 1.10f);
            ui.add(card, text, 8);
            if (!space.tags.isEmpty()) {
                LinearLayout tags = ui.chips(card);
                for (String tag : space.tags) {
                    TextView label = ui.roleTag(tag, MUTED);
                    LinearLayout.LayoutParams chip = new LinearLayout.LayoutParams(-2, -2);
                    chip.setMarginEnd(ui.dp(6));
                    tags.addView(label, chip);
                }
            }
            ui.add(parent, card, 19);
        }
        if (!blockHidden(space, state, "information") && !space.facts.isEmpty()) {
            LinearLayout card = sectionCard(get(R.string.spaces_information));
            for (SpaceData.Fact fact : space.facts) {
                card.addView(ui.infoFact(fact.label, fact.value, context.getDrawable(R.drawable.space_ui_info)));
            }
            ui.add(parent, card, 19);
        }
        if (!blockHidden(space, state, "links") && !space.links.isEmpty()) {
            LinearLayout card = sectionCard(get(R.string.spaces_link));
            for (SpaceData.Link link : space.links) {
                String title = link.title.isEmpty() ? link.url : link.title;
                String hostName = Uri.parse(link.url).getHost();
                card.addView(ui.infoLink(title, hostName == null ? "" : hostName,
                        context.getDrawable(R.drawable.space_ui_link), context.getDrawable(R.drawable.space_ui_external),
                        anchor -> linkMenu(anchor, title, link.url)));
            }
            ui.add(parent, card, 19);
        }
    }

    private void showPeople(LinearLayout parent, SpaceData.Space space, SpaceSession.Detail state) {
        if (!canReadContent(space)) {
            ui.add(parent, ui.section(get(R.string.spaces_people)), 14);
            ui.add(parent, ui.caption(get(R.string.spaces_locked)), 8);
            return;
        }
        List<Participant> people = new ArrayList<>();
        if (session.isMember(space)) {
            ParticipantProfile profile = host.participantProfile(space.roleId);
            String self = get("personal".equals(profile.id) ? R.string.spaces_you : R.string.spaces_you_subprofile);
            people.add(new Participant(profile, participantRole(space), self));
        }
        for (SpaceData.Person person : space.people) {
            ParticipantProfile source = host.participantProfile(person.id);
            ParticipantProfile profile = new ParticipantProfile(source.id, source.identity.withName(person.name),
                    person.occupation, source.online);
            people.add(new Participant(profile, participantRole(person.role), ""));
        }
        LinearLayout results = ui.column();
        EditText search = ui.search(get(R.string.spaces_people_search), state.participantsQuery, query -> {
            state.participantsQuery = query;
            fillPeople(results, people, state);
        });
        ui.styleRoomSearch(search, context.getDrawable(R.drawable.space_ui_search));
        ui.add(parent, search, 14);

        Set<Integer> roles = new LinkedHashSet<>();
        roles.add(0);
        for (Participant participant : people) {
            roles.add(participant.role);
        }
        if (!roles.contains(state.participantsRole)) {
            state.participantsRole = 0;
        }
        LinearLayout filters = ui.chips(parent);
        for (int role : roles) {
            ui.folderFilter(filters, get(role == 0 ? R.string.spaces_people_all_roles : role),
                    role == state.participantsRole, () -> {
                        state.participantsRole = role;
                        host.render();
                    });
        }
        ui.add(parent, results, 9);
        fillPeople(results, people, state);
    }

    private void fillPeople(LinearLayout results, List<Participant> people, SpaceSession.Detail state) {
        results.removeAllViews();
        String query = normalize(state.participantsQuery);
        for (Participant participant : people) {
            ParticipantProfile profile = participant.profile;
            if ((state.participantsRole != 0 && state.participantsRole != participant.role)
                    || !matches(profile.identity.name + " " + profile.occupation, query)) {
                continue;
            }
            int tint = participant.role == R.string.spaces_owner ? 0xffedcd85
                    : participant.role == R.string.spaces_admin ? 0xffc8afff : 0;
            ui.add(results, ui.participantRow(profile.identity, this::art, profile.occupation, participant.selfLabel,
                    get(participant.role), tint, profile.online, () -> host.open("profile:" + profile.id)), 0);
        }
        if (results.getChildCount() == 0) {
            ui.add(results, ui.hubText(get(R.string.spaces_people_empty), 13, TEXT, 600), 8);
            ui.add(results, ui.hubText(get(R.string.spaces_people_empty_hint), 11, MUTED, 450), 4);
        }
    }

    private int participantRole(SpaceData.Space space) {
        if (space.owns()) {
            return R.string.spaces_owner;
        }
        return !session.detail(space).rejoined && "admin".equals(space.membership)
                ? R.string.spaces_admin : R.string.spaces_member;
    }

    private int participantRole(String role) {
        if (role.equals(get(R.string.spaces_owner))) {
            return R.string.spaces_owner;
        }
        return role.equals(get(R.string.spaces_admin)) ? R.string.spaces_admin : R.string.spaces_member;
    }

    private LinearLayout sectionCard(String title) {
        LinearLayout card = ui.roomPanel(true);
        ui.add(card, ui.hubText(title, 15, TEXT, 650), 4);
        return card;
    }

    private boolean blockHidden(SpaceData.Space space, SpaceSession.Detail state, String key) {
        return state.hiddenBlocks.getOrDefault(key, space.hiddenBlocks.contains(key));
    }

    private void linkMenu(View anchor, String title, String url) {
        ConceptPopup.choose(context, anchor, title, translated(new int[] {R.string.spaces_copy}),
                new int[] {R.drawable.space_ui_link}, new String[] {url}, -1, index -> copyLink(title, url));
    }

    private void copyLink(String title, String url) {
        ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(title, url));
            Toast.makeText(context, get(R.string.spaces_copied), Toast.LENGTH_SHORT).show();
        }
    }

    private String role(SpaceData.Space space) {
        return session.detail(space).rejoined ? get(R.string.spaces_member) : space.role;
    }

    private String membership(SpaceData.Space space) {
        if (!session.isMember(space)) {
            return "";
        }
        return get(space.owns() ? R.string.spaces_owner
                : "admin".equals(space.membership) ? R.string.spaces_admin : R.string.spaces_member);
    }

    private String[] translated(int[] ids) {
        String[] result = new String[ids.length];
        for (int i = 0; i < ids.length; i++) {
            result[i] = get(ids[i]);
        }
        return result;
    }

    private Drawable art(String key) {
        if (key.isEmpty()) {
            return null;
        }
        int id = DemoResources.drawable(key);
        return id == 0 ? null : context.getDrawable(id);
    }

    private String get(int label, Object... args) {
        return args.length == 0 ? context.getString(label) : context.getString(label, args);
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(locale);
    }

    private boolean matches(String value, String query) {
        return query.isEmpty() || normalize(value).contains(query);
    }

    private AlertDialog.Builder dialog() {
        return new AlertDialog.Builder(activity);
    }
}
