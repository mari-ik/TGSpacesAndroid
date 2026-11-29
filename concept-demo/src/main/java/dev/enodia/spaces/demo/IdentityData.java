package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.enodia.spaces.ui.identity.IdentityPresentation;

final class IdentityData {
    enum Audience { EVERYONE, CONTACTS, NOBODY }

    static final class Privacy {
        final Audience audience;
        final Set<String> contexts;
        final boolean wall;
        final boolean career;
        final boolean spaces;
        final boolean mainLink;
        final boolean gifts;

        Privacy(Audience audience, Set<String> contexts, boolean wall, boolean career, boolean spaces, boolean mainLink,
                boolean gifts) {
            this.audience = audience;
            this.contexts = Collections.unmodifiableSet(new LinkedHashSet<>(contexts));
            this.wall = wall;
            this.career = career;
            this.spaces = spaces;
            this.mainLink = mainLink;
            this.gifts = gifts;
        }

        boolean permits(Profile viewer) {
            if (audience == Audience.EVERYONE) {
                return true;
            }
            return audience == Audience.CONTACTS && viewer != null && viewer.savedContact
                    && !Collections.disjoint(contexts, viewer.contextIds);
        }
    }

    static final class Experience {
        final String title;
        final String company;
        final String period;

        Experience(JSONObject source) throws JSONException {
            this(source.getString("title"), source.getString("company"), source.getString("period"));
        }

        Experience(String title, String company, String period) {
            this.title = title;
            this.company = company;
            this.period = period;
        }
    }

    static final class Profile {
        final String id;
        final IdentityPresentation presentation;
        final int headerTint;
        final String nameGiftId;
        final String avatarGiftId;
        final String identityLabel;
        final String username;
        final String occupation;
        final String bio;
        final String about;
        final String city;
        final String status;
        final String websiteLabel;
        final List<String> interests;
        final List<String> skills;
        final List<Experience> experience;
        final List<String> spaceIds;
        final List<String> contextIds;
        final Privacy privacy;
        final boolean owned;
        final boolean subprofile;
        final boolean savedContact;
        final boolean openToWork;

        Profile(String id, IdentityPresentation presentation, String username, String occupation, String status) {
            this.id = id;
            this.presentation = presentation;
            headerTint = presentation.tint;
            nameGiftId = "";
            avatarGiftId = "";
            identityLabel = presentation.name;
            this.username = username;
            this.occupation = occupation;
            bio = status;
            about = "";
            city = "";
            this.status = "";
            websiteLabel = "";
            interests = Collections.emptyList();
            skills = Collections.emptyList();
            experience = Collections.emptyList();
            spaceIds = Collections.emptyList();
            contextIds = Collections.singletonList(id);
            privacy = new Privacy(Audience.EVERYONE, Collections.singleton("personal"),
                    true, true, true, false, false);
            owned = true;
            subprofile = true;
            savedContact = false;
            openToWork = false;
        }

        Profile(JSONObject source) throws JSONException {
            id = source.getString("id");
            presentation = new IdentityPresentation(source.getString("name"), source.getString("photo"),
                    source.getString("nameGift"), source.getString("avatarGift"), source.getString("emojiStatus"),
                    tint(source.getString("tint")));
            String headerColor = source.optString("headerTint");
            headerTint = headerColor.matches("#[0-9a-fA-F]{6}") ? Color.parseColor(headerColor) : presentation.tint;
            nameGiftId = source.getString("nameGiftId");
            avatarGiftId = source.getString("avatarGiftId");
            identityLabel = source.getString("identityLabel");
            username = source.getString("username");
            occupation = source.getString("occupation");
            bio = source.getString("bio");
            about = source.getString("about");
            city = source.getString("city");
            status = source.getString("status");
            websiteLabel = source.getString("websiteLabel");
            interests = strings(source.getJSONArray("interests"));
            skills = strings(source.getJSONArray("skills"));
            List<Experience> jobs = new ArrayList<>();
            JSONArray entries = source.getJSONArray("experience");
            for (int index = 0; index < entries.length(); index++) {
                jobs.add(new Experience(entries.getJSONObject(index)));
            }
            experience = Collections.unmodifiableList(jobs);
            spaceIds = strings(source.getJSONArray("spaceIds"));
            contextIds = strings(source.getJSONArray("contextIds"));
            JSONObject preferences = source.getJSONObject("privacy");
            privacy = new Privacy(audience(preferences.getString("audience")),
                    new LinkedHashSet<>(strings(preferences.getJSONArray("contexts"))),
                    preferences.getBoolean("wall"), preferences.getBoolean("career"), preferences.getBoolean("spaces"),
                    preferences.getBoolean("mainLink"), preferences.getBoolean("gifts"));
            owned = source.getBoolean("owned");
            subprofile = source.getBoolean("subprofile");
            savedContact = source.getBoolean("savedContact");
            openToWork = source.getBoolean("openToWork");
        }
    }

    static final class Space {
        final String id;
        final String title;
        final String description;
        final String image;
        final int tint;
        final boolean publicSpace;

        Space(JSONObject source) throws JSONException {
            id = source.getString("id");
            title = source.getString("title");
            description = source.getString("description");
            image = source.getString("image");
            tint = tint(source.getString("tint"));
            publicSpace = source.getBoolean("public");
        }
    }

    static final class Post {
        final String id;
        final String authorId;
        final String text;
        final String time;
        final String image;
        final String audience;
        final int likes;
        final int comments;
        final boolean liked;

        Post(JSONObject source) throws JSONException {
            id = source.getString("id");
            authorId = source.getString("authorId");
            text = source.getString("text");
            time = source.getString("time");
            image = source.getString("image");
            audience = source.getString("audience");
            likes = source.getInt("likes");
            comments = source.getInt("comments");
            liked = source.getBoolean("liked");
        }
    }

    static final class Gift {
        final String id;
        final String profileId;
        final String title;
        final String author;
        final String authorSpaceId;
        final String artwork;
        final boolean visible;
        final boolean onShowcase;

        Gift(JSONObject source) throws JSONException {
            this(source.getString("id"), source.getString("profileId"), source.getString("title"),
                    source.getString("author"), source.getString("authorSpaceId"), source.getString("artwork"),
                    source.getBoolean("visible"), source.getBoolean("onShowcase"));
        }

        Gift(String id, String profileId, String title, String author, String authorSpaceId, String artwork,
             boolean visible, boolean onShowcase) {
            this.id = id;
            this.profileId = profileId;
            this.title = title;
            this.author = author;
            this.authorSpaceId = authorSpaceId;
            this.artwork = artwork;
            this.visible = visible;
            this.onShowcase = onShowcase;
        }
    }

    private final SpaceGiftData giftCatalog;
    private final Map<String, Profile> profiles = new LinkedHashMap<>();
    private final Map<String, Space> spaces = new LinkedHashMap<>();
    private final List<Post> posts = new ArrayList<>();
    private final Map<String, Gift> gifts = new LinkedHashMap<>();

    private IdentityData(JSONObject source, String language, SpaceGiftData giftCatalog) throws JSONException {
        this.giftCatalog = giftCatalog;
        if (!language.equals(source.getString("language"))) {
            throw new JSONException("Unexpected profile fixture language");
        }
        JSONArray profileEntries = source.getJSONArray("profiles");
        for (int index = 0; index < profileEntries.length(); index++) {
            Profile profile = new Profile(profileEntries.getJSONObject(index));
            if (profiles.put(profile.id, profile) != null) {
                throw new JSONException("Duplicate profile " + profile.id);
            }
        }
        JSONArray spaceEntries = source.getJSONArray("spaces");
        for (int index = 0; index < spaceEntries.length(); index++) {
            Space space = new Space(spaceEntries.getJSONObject(index));
            spaces.put(space.id, space);
        }
        JSONArray postEntries = source.getJSONArray("posts");
        for (int index = 0; index < postEntries.length(); index++) {
            posts.add(new Post(postEntries.getJSONObject(index)));
        }
        JSONArray giftEntries = source.getJSONArray("gifts");
        for (int index = 0; index < giftEntries.length(); index++) {
            JSONObject entry = giftEntries.getJSONObject(index);
            String designId = entry.optString("designId");
            Gift gift = designId.isEmpty() ? new Gift(entry) : productGift(entry.getString("id"),
                    entry.getString("profileId"), designId, entry.getBoolean("visible"),
                    entry.getBoolean("onShowcase"));
            gifts.put(gift.id, gift);
        }
    }

    static IdentityData fromJson(JSONObject source, String language, SpaceGiftData giftCatalog) throws JSONException {
        return new IdentityData(source, language, giftCatalog);
    }

    static IdentityData load(Context context, String language, SpaceGiftData giftCatalog) {
        String locale = "en".equals(language) ? "en" : "ru";
        try (InputStream source = context.getAssets().open("identity/profile-" + locale + ".json");
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int count;
            while ((count = source.read(chunk)) != -1) {
                buffer.write(chunk, 0, count);
            }
            return fromJson(new JSONObject(new String(buffer.toByteArray(), StandardCharsets.UTF_8)), locale, giftCatalog);
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Bundled profile data is invalid for " + locale, error);
        }
    }

    Profile profile(String id) {
        Profile profile = profiles.get(id);
        if (profile == null) {
            throw new IllegalArgumentException("Unknown profile " + id);
        }
        return profile;
    }

    List<Profile> ownedProfiles() {
        List<Profile> result = new ArrayList<>();
        for (Profile profile : profiles.values()) {
            if (profile.owned) {
                result.add(profile);
            }
        }
        return result;
    }

    List<Profile> contacts(String contextId) {
        List<Profile> result = new ArrayList<>();
        for (Profile profile : profiles.values()) {
            if (!profile.owned && profile.savedContact
                    && (contextId.isEmpty() || profile.contextIds.contains(contextId))) {
                result.add(profile);
            }
        }
        return result;
    }

    List<Space> spaces(Profile profile, boolean owner) {
        List<Space> result = new ArrayList<>();
        Iterable<String> ids = !owner && profile.owned && !profile.subprofile ? spaces.keySet() : profile.spaceIds;
        for (String id : ids) {
            Space space = spaces.get(id);
            if (owner || space.publicSpace) {
                result.add(space);
            }
        }
        return result;
    }

    List<Post> posts(Profile profile, boolean owner) {
        List<Post> result = new ArrayList<>();
        for (Post post : posts) {
            if (profile.id.equals(post.authorId) && (owner || "public".equals(post.audience))) {
                result.add(post);
            }
        }
        return result;
    }

    List<Gift> gifts(Profile profile) {
        List<Gift> result = new ArrayList<>();
        for (Gift gift : gifts.values()) {
            if (profile.id.equals(gift.profileId)) {
                result.add(gift);
            }
        }
        return result;
    }

    Space space(String id) {
        return spaces.get(id);
    }

    Gift productGift(String id, String profileId, String designId, boolean visible, boolean onShowcase) {
        SpaceGiftData.Product product = giftCatalog.product(designId);
        return new Gift(id, profileId, product.name, product.author, product.authorId, product.artwork,
                visible, onShowcase);
    }

    int giftTint(String artwork) {
        return giftCatalog.tintForArtwork(artwork);
    }

    static Drawable drawable(Context context, String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        if (key.startsWith("gift_legends_")) {
            return LegendsArtwork.load(context, key);
        }
        int id = DemoResources.drawable(key);
        return id == 0 ? null : context.getDrawable(id);
    }

    private static List<String> strings(JSONArray source) throws JSONException {
        List<String> result = new ArrayList<>(source.length());
        for (int index = 0; index < source.length(); index++) {
            result.add(source.getString(index));
        }
        return Collections.unmodifiableList(result);
    }

    private static Audience audience(String value) throws JSONException {
        switch (value) {
            case "everyone": return Audience.EVERYONE;
            case "contacts": return Audience.CONTACTS;
            case "nobody": return Audience.NOBODY;
            default: throw new JSONException("Unknown profile audience " + value);
        }
    }

    private static int tint(String color) {
        switch (color) {
            case "blue": return 0xff517d9e;
            case "pink": return 0xffa85f88;
            case "green": return 0xff5f8877;
            case "orange": return 0xff936b51;
            default: return 0xff79689d;
        }
    }
}
