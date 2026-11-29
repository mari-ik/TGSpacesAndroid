package dev.enodia.spaces.demo;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.Toast;

import java.text.Collator;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.enodia.spaces.ui.home.HomeViews;
import dev.enodia.spaces.ui.menu.ConceptPopup;

import static dev.enodia.spaces.ui.home.HomeViews.*;

final class HomeFlow implements Actions {
    interface Host {
        void render();
        void back();
        void open(String destination);
        void showHomeMenu(String destination, View anchor);
        void showInformationCard(String destination, View anchor);
        List<ShortcutGroup> shortcutGroups();
    }

    private final Context context;
    private final HomeData data;
    private final HomeSession session;
    private final Host host;
    private final HomeViews views;
    private final Locale locale;

    HomeFlow(Context context, HomeData data, HomeSession session, Host host) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.host = host;
        locale = context.getResources().getConfiguration().getLocales().get(0);
        views = new HomeViews(context, Theme.dark(), this::label, this::artwork, this);
    }

    View view() {
        return view(session.current());
    }

    View view(HomeSession.Destination destination) {
        switch (destination.page) {
            case HOME:
                Map<String, HomeViews.Tile> candidates = new LinkedHashMap<>();
                for (ShortcutGroup group : host.shortcutGroups()) {
                    for (HomeViews.Tile tile : group.options) {
                        candidates.put(tile.id, tile);
                    }
                }
                for (HomeData.Tile fixture : data.shortcuts) {
                    HomeViews.Tile dynamic = candidates.get(fixture.id);
                    if (dynamic != null && fixture.hasLogo && artwork(dynamic.artwork) == null) {
                        candidates.put(fixture.id, new HomeViews.Tile(dynamic.id, dynamic.title, dynamic.subtitle,
                                fixture.artwork, dynamic.unread));
                    }
                }
                List<HomeViews.Tile> shortcuts = new ArrayList<>();
                for (String id : session.shortcuts) {
                    HomeViews.Tile tile = candidates.get(id);
                    if (tile != null) {
                        shortcuts.add(tile);
                    }
                }
                List<HomeViews.Tile> features = new ArrayList<>(data.features.size());
                for (HomeData.Tile feature : data.features) {
                    String subtitle = "gifts".equals(feature.id) ? label("gift_catalog_summary") : feature.subtitle;
                    features.add(new HomeViews.Tile(feature.id, feature.title, subtitle, feature.artwork,
                            0, feature.canInstall && !session.isInstalled(feature.id)));
                }
                return views.home(shortcuts, features, tiles(data.categories), session.homeScroll,
                        value -> session.homeScroll = value);
            case MARKET:
                return market();
            case FEATURE:
            case LISTING:
                HomeData.Listing listing = data.listing(destination.id);
                boolean assistant = "assistants".equals(listing.kind);
                String action = assistant && !session.isInstalled(listing.id) ? "add"
                        : assistant && !session.isAssistantReady(listing.id) ? "model_settings" : "open";
                return views.detail(entry(listing), label(action), session.isFavorite(listing.id),
                        (id, title, copy, stars) -> {
                            session.publishReview(id, title, copy, stars);
                            host.render();
                        }, CatalogPreviews.create(context, listing.id), assistant || "cocoon".equals(listing.id),
                        destination.page == HomeSession.Page.FEATURE);
            case ASSISTANT_CONNECTION:
                return connection(data.listing(destination.id));
            case ASSISTANT_CHAT:
                return conversation(data.listing(destination.id));
            default:
                throw new IllegalStateException("Route belongs to another screen: " + destination.page);
        }
    }

    View customizedHome(View dock) {
        return views.customizedHome(view(session.previous()), dock, host.shortcutGroups(), session.shortcutDraft,
                session.shortcutExpansion, session.shortcutDraftScroll, value -> session.shortcutDraftScroll = value);
    }

    private View market() {
        List<HomeData.Listing> listings = data.catalog(session.category, "", "", session.mine, session);
        if (session.officialOnly) {
            listings.removeIf(listing -> !listing.official);
        }
        Comparator<HomeData.Listing> downloads =
                Comparator.comparingInt((HomeData.Listing item) -> item.downloads).reversed();
        switch (session.marketSort) {
            case RATING:
                listings.sort(Comparator.comparingDouble((HomeData.Listing item) -> item.rating)
                        .reversed().thenComparing(downloads));
                break;
            case NAME:
                listings.sort(Comparator.comparing(item -> item.title, Collator.getInstance(locale)));
                break;
            default:
                listings.sort(downloads);
        }
        Map<String, HomeViews.Tile> filters = new LinkedHashMap<>();
        for (HomeData.Listing listing : listings) {
            for (String tag : listing.tags) {
                filters.putIfAbsent(tag, new HomeViews.Tile(tag, tag, "", ""));
            }
        }
        if (!session.tag.isEmpty() && !filters.containsKey(session.tag)) {
            session.tag = "";
        }
        List<HomeViews.Entry> entries = new ArrayList<>();
        for (HomeData.Listing listing : listings) {
            if (session.tag.isEmpty() || listing.tags.contains(session.tag)) {
                entries.add(entry(listing));
            }
        }
        List<HomeViews.Entry> installed = new ArrayList<>();
        if (!session.mine) {
            for (HomeData.Listing listing : data.catalog(session.category, "", "", true, session)) {
                if (!session.officialOnly || listing.official) {
                    installed.add(entry(listing));
                }
            }
        }
        List<HomeViews.Tile> categories = new ArrayList<>();
        for (HomeData.Tile destination : data.categories) {
            if (destination.id.equals(destination.kind)) {
                categories.add(destination.view());
            }
        }
        return views.market(categories, session.category, new ArrayList<>(filters.values()),
                session.tag, session.query, session.mine, entries, installed,
                label(session.marketSort.label),
                label("official_extensions"), session.officialOnly);
    }

    private void showMarketSort(View anchor) {
        HomeSession.MarketSort[] order = HomeSession.MarketSort.values();
        String[] options = new String[order.length];
        for (int index = 0; index < order.length; index++) {
            options[index] = label(order[index].label);
        }
        ConceptPopup.choose(context, anchor, label("sort"), options, null, null,
                session.marketSort.ordinal(), index -> {
                    session.marketSort = order[index];
                    host.render();
                });
    }

    private View connection(HomeData.Listing listing) {
        HomeSession.Mode selected = session.selectedMode;
        HomeSession.Mode current = session.mode(listing.id);
        boolean own = selected == HomeSession.Mode.OWN;
        boolean active = selected == current;
        int remaining = session.requestsLeft(listing.id);
        boolean ready = active && (own || remaining > 0);
        String status = active ? own ? label("model_own_active")
                : format("model_telegram_active", remaining, data.requestAllowance) : "";
        String action = ready ? label("model_open_dialog") : own ? label("model_use_own")
                : format("model_buy_demo", data.priceStars);
        List<Line> details = own
                ? Arrays.asList(new Line(label("own_provider"), label("model_own_provider")),
                          new Line(label("own_model"), label("model_own_value")),
                          new Line(label("own_key"), "•••• •••• ••••"))
                : Arrays.asList(new Line(format("model_requests_period", data.requestAllowance, data.periodDays), ""),
                          new Line(label("model_auto_choice"), ""),
                          new Line(label("model_provider_free"), ""));
        String note = own || active ? label("demo_only")
                : label("model_telegram_terms") + "\n" + label("demo_only");
        HomeViews.ConnectionPresentation wording = new HomeViews.ConnectionPresentation(
                format("model_intro", listing.title), label(own ? "model_own_heading" : "model_personal"),
                label(own ? "model_own_help" : "model_telegram_caption"), own ? "" : Integer.toString(data.priceStars),
                own ? "" : format("model_billing_period", data.periodDays), status, note);
        return views.connection(entry(listing), tiles(data.modes), own ? "own" : "telegram", details,
                wording, action, current != null, ready);
    }

    private View conversation(HomeData.Listing listing) {
        int remaining = session.requestsLeft(listing.id);
        String status = remaining < 0 ? label("ready") : format("requests_left", remaining, data.requestAllowance);
        List<HomeViews.Tile> prompts = new ArrayList<>();
        for (HomeData.Prompt prompt : data.prompts(listing.id)) {
            prompts.add(prompt.view());
        }
        List<Message> messages = new ArrayList<>();
        DateFormat timeFormat = DateFormat.getTimeInstance(DateFormat.SHORT, locale);
        for (HomeSession.Exchange exchange : session.conversation(listing.id)) {
            String time = timeFormat.format(new Date(exchange.timeMillis));
            messages.add(new Message(exchange.question, time, true));
            messages.add(new Message(exchange.answer, time, false));
        }
        return views.conversation(entry(listing), label("assistant"), status, prompts, messages,
                !data.preconfiguredAssistants.contains(listing.id));
    }

    @Override
    public void perform(String action, String id) {
        perform(action, id, null);
    }

    @Override
    public void perform(String action, String id, View anchor) {
        switch (action) {
            case BACK:
                host.back();
                return;
            case MARKET:
                openMarket(id);
                break;
            case CATEGORY:
                session.selectCategory(id);
                break;
            case OFFICIAL:
                session.officialOnly = !session.officialOnly;
                break;
            case FILTER:
                session.tag = session.tag.equals(id) ? "" : id;
                break;
            case MINE:
                session.mine = Boolean.parseBoolean(id);
                session.tag = "";
                break;
            case SORT:
                showMarketSort(anchor);
                return;
            case RESET:
                session.officialOnly = false;
                session.mine = false;
                session.tag = "";
                session.query = "";
                break;
            case CUSTOMIZE:
                session.shortcutDraft.clear();
                session.shortcutDraft.addAll(session.shortcuts);
                session.shortcutExpansion.clear();
                session.shortcutDraftScroll = 0;
                session.open(HomeSession.Page.CUSTOMIZE, "");
                break;
            case CUSTOMIZE_TOGGLE:
                if (!session.shortcutDraft.remove(id)) {
                    session.shortcutDraft.add(id);
                }
                return;
            case CUSTOMIZE_SAVE:
                session.shortcuts.clear();
                session.shortcuts.addAll(session.shortcutDraft);
                host.back();
                return;
            case SHORTCUT:
                for (HomeData.Tile shortcut : data.shortcuts) {
                    if (shortcut.id.equals(id)) {
                        openDestination(shortcut.destination);
                        return;
                    }
                }
                if (id.startsWith("tool:")) {
                    String[] fields = id.split(":", 3);
                    session.open(HomeSession.Page.LISTING, fields[2]);
                    host.render();
                } else {
                    host.open(id);
                }
                return;
            case FEATURE:
                if ("gifts".equals(id)) {
                    host.open("gift-catalog");
                    return;
                }
                for (HomeData.Tile feature : data.features) {
                    if (feature.id.equals(id)) {
                        if (feature.destination.startsWith("info:")) {
                            host.showInformationCard(feature.destination, anchor);
                        } else {
                            openDestination(feature.destination);
                        }
                        return;
                    }
                }
                return;
            case DETAIL:
                session.open(HomeSession.Page.LISTING, id);
                break;
            case ENTRY_ACTION:
                entryAction(data.listing(id));
                break;
            case FAVORITE:
                session.toggleFavorite(id);
                break;
            case SHARE:
                ClipboardManager clipboard = context.getSystemService(ClipboardManager.class);
                if (clipboard != null) {
                    HomeData.Listing listing = data.listing(id);
                    Uri referenceLink = Uri.parse("https://tg.enodia.ru/").buildUpon()
                            .appendQueryParameter("view", "tool")
                            .appendQueryParameter("id", listing.id)
                            .appendQueryParameter("kind", listing.kind)
                            .build();
                    clipboard.setPrimaryClip(ClipData.newPlainText(listing.title, referenceLink.toString()));
                    Toast.makeText(context, label("copied"), Toast.LENGTH_SHORT).show();
                }
                return;
            case MODE:
                session.selectedMode = mode(id);
                break;
            case CONNECT:
                String assistant = session.current().id;
                session.connect(assistant, mode(id));
                session.selectPersonalAssistant(assistant);
                session.replace(HomeSession.Page.ASSISTANT_CHAT, assistant);
                break;
            case DISCONNECT:
                String disconnected = session.current().id;
                session.disconnect(disconnected);
                session.replace(HomeSession.Page.LISTING, disconnected);
                break;
            case PROMPT:
                reply(id);
                break;
            case MODEL_SETTINGS:
                openSettings(session.current().id);
                break;
            case ASSISTANT_CHOOSER:
                showPersonalAssistantChooser(anchor);
                return;
            case MENU:
                host.showHomeMenu(id, anchor);
                return;
            default:
                throw new IllegalArgumentException("Unknown Home action " + action);
        }
        host.render();
    }

    @Override
    public void search(String query) {
        session.query = query;
    }

    private void openMarket(String category) {
        session.selectCategory(data.defaultKind);
        session.tag = "";
        for (HomeData.Tile choice : data.categories) {
            if (choice.id.equals(category)) {
                session.selectCategory(choice.kind);
                session.tag = choice.tag;
                break;
            }
        }
        session.officialOnly = false;
        session.mine = false;
        session.query = "";
        session.open(HomeSession.Page.MARKET, "");
    }

    private void openDestination(String destination) {
        if (destination.equals("assistant:personal")) {
            openPersonalAssistant();
            host.render();
        } else if (destination.startsWith("market:")) {
            String[] parts = destination.split(":", 3);
            if (parts.length == 3) {
                session.open(HomeSession.Page.FEATURE, parts[2]);
            } else {
                openMarket(parts[1]);
            }
            host.render();
        } else {
            host.open(destination);
        }
    }

    void openPersonalAssistant() {
        entryAction(preferredPersonalAssistant());
    }

    ProfileFlow.AssistantSummary personalAssistantSummary() {
        HomeData.Listing assistant = preferredPersonalAssistant();
        HomeSession.Mode mode = session.mode(assistant.id);
        String status = assistant.tagline;
        if (!data.preconfiguredAssistants.contains(assistant.id)) {
            int label = mode == null ? R.string.identity_profile_assistant_disconnected
                    : mode == HomeSession.Mode.OWN ? R.string.identity_profile_assistant_own
                    : R.string.identity_profile_assistant_telegram;
            status = context.getString(label);
        }
        return new ProfileFlow.AssistantSummary(assistant.title, status, assistant.artwork);
    }

    private HomeData.Listing preferredPersonalAssistant() {
        return data.listing(session.preferredPersonalAssistant(data.preferredAssistant));
    }

    private void showPersonalAssistantChooser(View anchor) {
        List<HomeData.Listing> installed = data.catalog("assistants", "", "", true, session);
        HomeData.Listing preferred = preferredPersonalAssistant();
        int add = installed.size();
        String[] names = new String[add + 1];
        String[] details = new String[names.length];
        for (int index = 0; index < add; index++) {
            HomeData.Listing assistant = installed.get(index);
            names[index] = assistant.title;
            details[index] = assistant.tagline;
        }
        names[add] = context.getString(R.string.identity_profile_add_assistant);
        ConceptPopup.chooseWithArtwork(context, anchor, context.getString(R.string.identity_profile_choose_assistant),
                names, details, index -> {
                    android.widget.ImageView mark = new android.widget.ImageView(context);
                    if (index == add) {
                        mark.setImageResource(dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus);
                        mark.setColorFilter(0xff99d6e8);
                    } else {
                        mark.setImageDrawable(artwork(installed.get(index).artwork));
                    }
                    return mark;
                }, installed.indexOf(preferred), index -> {
                    if (index == add) {
                        openMarket("assistants");
                    } else {
                        entryAction(installed.get(index));
                    }
                    host.render();
                });
    }

    private void entryAction(HomeData.Listing listing) {
        if ("assistants".equals(listing.kind)) {
            session.install(listing.id);
            session.selectPersonalAssistant(listing.id);
            if (session.isAssistantReady(listing.id)) {
                session.open(HomeSession.Page.ASSISTANT_CHAT, listing.id);
            } else {
                openSettings(listing.id);
            }
        } else if ("cocoon".equals(listing.id)) {
            session.install(listing.id);
            host.open("extension:" + listing.id);
        }
    }

    private void openSettings(String id) {
        HomeSession.Mode connected = session.mode(id);
        session.selectedMode = connected != null ? connected : HomeSession.Mode.TELEGRAM;
        session.open(HomeSession.Page.ASSISTANT_CONNECTION, id);
    }

    private void reply(String promptId) {
        String assistant = session.current().id;
        for (HomeData.Prompt prompt : data.prompts(assistant)) {
            if (prompt.id.equals(promptId)) {
                if (!session.reply(assistant, prompt.question, prompt.answer, System.currentTimeMillis())) {
                    Toast.makeText(context, label("request_limit"), Toast.LENGTH_SHORT).show();
                }
                return;
            }
        }
    }

    private HomeViews.Entry entry(HomeData.Listing listing) {
        NumberFormat number = NumberFormat.getNumberInstance(locale);
        android.icu.text.CompactDecimalFormat compact = android.icu.text.CompactDecimalFormat.getInstance(
                locale, android.icu.text.CompactDecimalFormat.CompactStyle.SHORT);
        compact.setMaximumSignificantDigits(3);
        String downloads = compact.format(listing.downloads);
        return listing.view(session.isInstalled(listing.id), Arrays.asList(
                new Line(label("score"), number.format(listing.rating)),
                new Line(label("downloads"), downloads)), session.reviews(listing.id));
    }

    private static List<HomeViews.Tile> tiles(List<HomeData.Tile> source) {
        List<HomeViews.Tile> result = new ArrayList<>(source.size());
        for (HomeData.Tile tile : source) {
            result.add(tile.view());
        }
        return result;
    }

    private Drawable artwork(String key) {
        if (key.equals("market_banner")) {
            key = data.marketBannerArtwork;
        }
        int id = DemoResources.drawable(key);
        return id == 0 ? null : context.getDrawable(id);
    }

    private String label(String key) {
        if (key.equals("market_banner_title")) {
            return data.marketBannerTitle;
        }
        if (key.equals("market_banner_subtitle")) {
            return data.marketBannerSubtitle;
        }
        return format(key);
    }

    private String format(String key, Object... arguments) {
        int id = DemoResources.string("home_" + key);
        if (id == 0) {
            throw new IllegalArgumentException("Missing Home string " + key);
        }
        return arguments.length == 0 ? context.getString(id) : context.getString(id, arguments);
    }

    private static HomeSession.Mode mode(String id) {
        switch (id) {
            case "telegram":
                return HomeSession.Mode.TELEGRAM;
            case "own":
                return HomeSession.Mode.OWN;
            default:
                throw new IllegalArgumentException("Unknown assistant mode " + id);
        }
    }
}
