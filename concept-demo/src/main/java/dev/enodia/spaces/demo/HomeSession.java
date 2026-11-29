package dev.enodia.spaces.demo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import dev.enodia.spaces.ui.home.HomeViews;

/** Navigation and user actions for one demo process. */
final class HomeSession {
    enum Page {
        HOME, CUSTOMIZE, FEATURE, MARKET, LISTING, ASSISTANT_CONNECTION, ASSISTANT_CHAT, REPLY_BOTS, SPACE_ASSISTANT, PROFILE_GIFTS, PROFILE_GIFT, SPACE_GIFTS, COCOON, LIVE, POST, ARTICLE, DISCUSSION, SAVED, PROFILE, SPACES, CHATS, CONTACTS, CHAT,
        LIVE_FOCUS, COMPOSE_PUBLICATION, SETTINGS, GIFT_CATALOG
    }

    enum Mode {
        TELEGRAM, OWN
    }

    enum MarketSort {
        DOWNLOADS("sort_downloads"), RATING("sort_rating"), NAME("sort_name");

        final String label;

        MarketSort(String label) {
            this.label = label;
        }
    }

    static final class Destination {
        final Page page;
        final String id;

        Destination(Page page, String id) {
            this.page = page;
            this.id = id;
        }
    }

    static final class Exchange {
        final String question;
        final String answer;
        final long timeMillis;

        Exchange(String question, String answer, long timeMillis) {
            this.question = question;
            this.answer = answer;
            this.timeMillis = timeMillis;
        }
    }

    private static final Destination HOME = new Destination(Page.HOME, "");

    private final Deque<Destination> history = new ArrayDeque<>();
    private final Set<String> installed;
    private final Set<String> favorites = new HashSet<>();
    private final Set<String> preconfiguredAssistants;
    private final int requestAllowance;
    private final Map<String, Assistant> assistants = new HashMap<>();
    private final Map<String, List<HomeViews.Review>> reviews = new HashMap<>();
    final Set<String> shortcuts = new LinkedHashSet<>();
    final Set<String> shortcutDraft = new LinkedHashSet<>();
    final Map<Integer, Boolean> shortcutExpansion = new HashMap<>();
    int homeScroll;
    int shortcutDraftScroll;
    String category;
    String tag = "";
    String query = "";
    boolean mine;
    MarketSort marketSort = MarketSort.DOWNLOADS;
    boolean officialOnly;
    boolean doNotDisturb;
    Mode selectedMode = Mode.TELEGRAM;
    private String preferredPersonalAssistant;

    HomeSession(Set<String> initiallyInstalled, Set<String> preconfiguredAssistants, int requestAllowance) {
        if (!initiallyInstalled.containsAll(preconfiguredAssistants) || requestAllowance <= 0) {
            throw new IllegalArgumentException("Invalid initial assistant state");
        }
        this.installed = new HashSet<>(initiallyInstalled);
        this.preconfiguredAssistants = new HashSet<>(preconfiguredAssistants);
        this.requestAllowance = requestAllowance;
        history.push(HOME);
    }

    Destination current() {
        return history.element();
    }

    Destination previous() {
        java.util.Iterator<Destination> entries = history.iterator();
        entries.next();
        return entries.hasNext() ? entries.next() : HOME;
    }

    void open(Page page, String id) {
        if (page == Page.HOME) {
            home();
            return;
        }
        if (current().page != page || !current().id.equals(id)) {
            history.push(new Destination(page, Objects.requireNonNull(id)));
        }
    }

    void replace(Page page, String id) {
        back();
        open(page, id);
    }

    void home() {
        history.clear();
        history.push(HOME);
    }

    boolean back() {
        if (history.size() == 1) {
            return false;
        }
        history.pop();
        return true;
    }

    boolean isInstalled(String id) {
        return installed.contains(id);
    }

    void selectCategory(String kind) {
        if (!Objects.equals(category, kind)) {
            category = kind;
            tag = "";
        }
    }

    void install(String id) {
        installed.add(id);
    }

    String preferredPersonalAssistant(String initialId) {
        return preferredPersonalAssistant != null ? preferredPersonalAssistant : initialId;
    }

    void selectPersonalAssistant(String id) {
        preferredPersonalAssistant = id;
    }

    boolean isFavorite(String id) {
        return favorites.contains(id);
    }

    void toggleFavorite(String id) {
        if (!favorites.remove(id)) {
            favorites.add(id);
        }
    }

    boolean isAssistantReady(String id) {
        return isInstalled(id)
                && (preconfiguredAssistants.contains(id) || assistants.containsKey(id));
    }

    Mode mode(String id) {
        Assistant assistant = assistants.get(id);
        return assistant != null ? assistant.mode : null;
    }

    void disconnect(String id) {
        assistants.remove(id);
    }

    void connect(String id, Mode mode) {
        if (!isInstalled(id) || preconfiguredAssistants.contains(id)) {
            throw new IllegalStateException("Only an installed configurable assistant can be connected");
        }
        assistants.computeIfAbsent(id, key -> new Assistant()).mode = Objects.requireNonNull(mode);
    }

    int requestsLeft(String id) {
        Assistant assistant = assistants.get(id);
        return assistant != null && assistant.mode == Mode.TELEGRAM
                ? requestAllowance - assistant.requestsUsed : -1;
    }

    List<Exchange> conversation(String id) {
        Assistant assistant = assistants.get(id);
        return assistant == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(assistant.conversation);
    }

    boolean reply(String id, String question, String answer, long timeMillis) {
        if (!isAssistantReady(id) || requestsLeft(id) == 0) {
            return false;
        }
        Assistant assistant = assistants.computeIfAbsent(id, key -> new Assistant());
        assistant.conversation.add(new Exchange(question, answer, timeMillis));
        if (assistant.mode == Mode.TELEGRAM) {
            assistant.requestsUsed++;
        }
        return true;
    }

    List<HomeViews.Review> reviews(String listingId) {
        List<HomeViews.Review> entries = reviews.get(listingId);
        return entries == null ? Collections.emptyList() : Collections.unmodifiableList(entries);
    }

    void publishReview(String listingId, String title, String body, int stars) {
        reviews.computeIfAbsent(listingId, key -> new ArrayList<>())
                .add(0, new HomeViews.Review(title, body, stars, ""));
    }

    private static final class Assistant {
        Mode mode;
        int requestsUsed;
        final List<Exchange> conversation = new ArrayList<>();
    }
}
