package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import dev.enodia.spaces.ui.home.HomeViews;

/** Bilingual, bundled sample data for the dashboard and catalog. */
final class HomeData {
    static final class Tile {
        final String id;
        final String title;
        final String subtitle;
        final String artwork;
        final String destination;
        final String kind;
        final String tag;
        final boolean hasLogo;
        final boolean canInstall;

        Tile(JSONObject source, String title, String subtitle) throws JSONException {
            id = source.getString("id");
            this.title = source.getString(title);
            this.subtitle = subtitle == null ? "" : source.optString(subtitle);
            hasLogo = !source.isNull("logo");
            artwork = hasLogo ? source.getString("logo") : source.optString("icon");
            canInstall = !source.isNull("installed");
            destination = source.optString("destination", id);
            kind = source.optString("kind", id);
            tag = source.isNull("tag") ? "" : source.optString("tag");
        }

        HomeViews.Tile view() {
            return new HomeViews.Tile(id, title, subtitle, artwork);
        }
    }

    static final class Listing {
        final String id;
        final String kind;
        final String title;
        final String tagline;
        final String description;
        final String developer;
        final String artwork;
        final boolean official;
        final boolean publicListing;
        final double rating;
        final int downloads;
        final List<String> tags;
        final List<String> features;
        private final String searchText;
        private final String markLetter;
        private final int markTint;
        private final List<HomeViews.Preview> previews;
        private final List<HomeViews.Review> reviews;
        private final String ratingLabel;
        private final String ratingCountLabel;

        Listing(JSONObject source, Locale locale) throws JSONException {
            id = source.getString("id");
            kind = source.getString("kind");
            title = source.getString("name");
            tagline = source.getString("tagline");
            description = source.getString("description");
            artwork = source.isNull("logo") ? source.optString("icon") : source.getString("logo");
            markLetter = source.isNull("letter") ? "" : source.optString("letter");
            markTint = Color.parseColor(source.optString("tint", "#b5a0df"));
            developer = source.optString("developer");
            official = source.optBoolean("official");
            publicListing = source.getBoolean("public");
            rating = source.optDouble("rating", 0);
            downloads = source.optInt("downloads");
            tags = strings(source.getJSONArray("tags"));
            features = strings(source.getJSONArray("features"));
            searchText = (title + " " + tagline + " " + source.optString("username") + " "
                    + String.join(" ", strings(source.getJSONArray("searchNames"))) + " "
                    + String.join(" ", tags)).toLowerCase(locale);
            previews = previews(source);
            reviews = readReviews(source.getJSONArray("reviews"), locale);
            NumberFormat score = NumberFormat.getNumberInstance(locale);
            score.setMinimumFractionDigits(1);
            score.setMaximumFractionDigits(1);
            ratingLabel = score.format(rating);
            ratingCountLabel = NumberFormat.getIntegerInstance(locale).format(source.getInt("ratingCount"));
        }

        HomeViews.Entry view(boolean installed, List<HomeViews.Line> metrics) {
            return view(installed, metrics, Collections.emptyList());
        }

        HomeViews.Entry view(boolean installed, List<HomeViews.Line> metrics, List<HomeViews.Review> sessionReviews) {
            List<HomeViews.Review> displayedReviews = new ArrayList<>(sessionReviews);
            displayedReviews.addAll(reviews);
            return new HomeViews.Entry(id, kind, title, tagline, description, artwork, developer,
                    official, metrics, tags, features, installed, Collections.singletonList(searchText),
                    previews, displayedReviews, ratingLabel, ratingCountLabel, markLetter, markTint);
        }

        private List<HomeViews.Preview> previews(JSONObject source) throws JSONException {
            List<String> tasks = strings(source.getJSONArray("previewTasks"));
            if (tasks.isEmpty() && !tagline.isEmpty()) {
                tasks = Collections.singletonList(tagline);
            }
            List<HomeViews.Preview> result = new ArrayList<>(Math.min(2, tasks.size()));
            for (int index = 0; index < Math.min(2, tasks.size()); index++) {
                String answer = index < features.size() ? features.get(index) : tagline;
                String suggestion = features.isEmpty() ? "" : features.get((index + 1) % features.size());
                result.add(new HomeViews.Preview(tasks.get(index), answer, suggestion, markTint));
            }
            return result;
        }

        private static List<HomeViews.Review> readReviews(JSONArray source, Locale locale) throws JSONException {
            DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern(
                    "en".equals(locale.getLanguage()) ? "MMM d" : "d MMM", locale);
            List<HomeViews.Review> result = new ArrayList<>(source.length());
            for (int index = 0; index < source.length(); index++) {
                JSONObject entry = source.getJSONObject(index);
                try {
                    String date = LocalDate.parse(entry.getString("date")).format(dateFormat);
                    result.add(new HomeViews.Review(entry.getString("author"), entry.getString("text"),
                            entry.getInt("rating"), date));
                } catch (DateTimeParseException | IllegalArgumentException error) {
                    JSONException invalid = new JSONException("Invalid catalog review at index " + index);
                    invalid.initCause(error);
                    throw invalid;
                }
            }
            return result;
        }
    }

    static final class Prompt {
        final String id;
        final String question;
        final String answer;

        Prompt(JSONObject source) throws JSONException {
            id = source.getString("id");
            question = source.getString("question");
            answer = source.getString("answer");
        }

        HomeViews.Tile view() {
            return new HomeViews.Tile(id, question, "", "");
        }
    }

    final List<Tile> shortcuts;
    final List<Tile> features;
    final List<Tile> categories;
    final List<Tile> modes;
    final String defaultKind;
    final Set<String> initiallyInstalled;
    final Set<String> preconfiguredAssistants;
    final String preferredAssistant;
    final int priceStars;
    final int periodDays;
    final int requestAllowance;
    final String marketBannerTitle;
    final String marketBannerSubtitle;
    final String marketBannerArtwork;
    private final Locale locale;
    private final Map<String, Listing> listings = new LinkedHashMap<>();
    private final Map<String, List<Prompt>> prompts = new LinkedHashMap<>();

    static HomeData load(Context context, String language) {
        String locale = "en".equals(language) ? "en" : "ru";
        try (InputStream input = context.getAssets().open("home/home-" + locale + ".json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            return new HomeData(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)), locale);
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Bundled Home data is invalid for " + locale, error);
        }
    }

    private HomeData(JSONObject source, String language) throws JSONException {
        if (source.getInt("schemaVersion") != 1 || !language.equals(source.getString("language"))) {
            throw new JSONException("Unsupported Home fixture");
        }
        locale = Locale.forLanguageTag(language);
        JSONObject home = source.getJSONObject("home");
        shortcuts = tiles(home.getJSONArray("shortcuts"), "label", "subtitle");
        features = tiles(home.getJSONArray("features"), "title", "summary");
        categories = tiles(home.getJSONArray("marketCategories"), "label", null);
        JSONObject banner = home.getJSONObject("marketBanner");
        marketBannerTitle = banner.getString("title");
        marketBannerSubtitle = banner.getString("subtitle");
        marketBannerArtwork = banner.getString("logo");

        JSONObject catalog = source.getJSONObject("catalog");
        defaultKind = catalog.getString("defaultKind");
        JSONArray entries = catalog.getJSONArray("entries");
        for (int index = 0; index < entries.length(); index++) {
            Listing listing = new Listing(entries.getJSONObject(index), locale);
            if (listings.put(listing.id, listing) != null) {
                throw new JSONException("Duplicate catalog item " + listing.id);
            }
        }
        JSONObject initial = catalog.getJSONObject("installed");
        Set<String> installed = new LinkedHashSet<>();
        for (String kind : new String[] {"miniapps", "bots", "assistants"}) {
            installed.addAll(strings(initial.getJSONArray(kind)));
        }
        initiallyInstalled = Collections.unmodifiableSet(installed);

        JSONObject assistants = source.getJSONObject("assistants");
        preferredAssistant = assistants.getString("preferredId");
        JSONObject plan = assistants.getJSONObject("plan");
        priceStars = plan.getInt("priceStars");
        periodDays = plan.getInt("periodDays");
        requestAllowance = plan.getInt("requests");
        modes = tiles(assistants.getJSONArray("modes"), "title", "subtitle");
        JSONObject conversations = assistants.getJSONObject("conversations");
        Set<String> ready = new LinkedHashSet<>();
        for (String id : listings.keySet()) {
            if (!conversations.has(id)) {
                continue;
            }
            JSONObject configuration = conversations.getJSONObject(id);
            if (!configuration.getBoolean("requiresModel")) {
                ready.add(id);
            }
            List<Prompt> examples = new ArrayList<>();
            JSONArray questions = configuration.getJSONArray("prompts");
            for (int index = 0; index < questions.length(); index++) {
                examples.add(new Prompt(questions.getJSONObject(index)));
            }
            prompts.put(id, Collections.unmodifiableList(examples));
        }
        preconfiguredAssistants = Collections.unmodifiableSet(ready);
    }

    Listing listing(String id) {
        Listing listing = listings.get(id);
        if (listing == null) {
            throw new IllegalArgumentException("Unknown catalog item " + id);
        }
        return listing;
    }

    List<Listing> catalog(String kind, String tag, String query, boolean mine, HomeSession session) {
        String normalized = query.trim().toLowerCase(locale);
        List<Listing> result = new ArrayList<>();
        for (Listing listing : listings.values()) {
            boolean available = mine ? session.isInstalled(listing.id) : listing.publicListing;
            if (available && listing.kind.equals(kind) && (tag.isEmpty() || listing.tags.contains(tag))
                    && (normalized.isEmpty() || listing.searchText.contains(normalized))) {
                result.add(listing);
            }
        }
        return result;
    }

    List<Prompt> prompts(String id) {
        return prompts.getOrDefault(id, Collections.emptyList());
    }

    private static List<String> strings(JSONArray source) throws JSONException {
        List<String> result = new ArrayList<>(source.length());
        for (int index = 0; index < source.length(); index++) {
            result.add(source.getString(index));
        }
        return Collections.unmodifiableList(result);
    }

    private static List<Tile> tiles(JSONArray source, String title, String subtitle) throws JSONException {
        List<Tile> result = new ArrayList<>(source.length());
        for (int index = 0; index < source.length(); index++) {
            result.add(new Tile(source.getJSONObject(index), title, subtitle));
        }
        return Collections.unmodifiableList(result);
    }
}
