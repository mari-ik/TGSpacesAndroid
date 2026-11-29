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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.messaging.MessagingViews;

final class MessagingData {
    static final String PERSONAL = "personal";

    enum Kind { DIRECT, GROUP, CHANNEL }

    static final class Thread {
        final String id;
        final Kind kind;
        final String contextId;
        final int contextTint;
        final String spaceId;
        final String spaceName;
        final IdentityPresentation mark;
        final boolean initiallyVisible;
        final boolean canWrite;
        final boolean needsReply;
        final boolean pinned;
        final boolean muted;
        final int unread;
        final long order;
        final List<MessagingViews.Message> messages;

        Thread(JSONObject source) throws JSONException {
            id = source.getString("id");
            switch (source.getString("kind")) {
                case "group": kind = Kind.GROUP; break;
                case "channel": kind = Kind.CHANNEL; break;
                case "direct": kind = Kind.DIRECT; break;
                default: throw new JSONException("Unknown conversation type");
            }
            contextId = source.getString("context");
            String color = source.optString("contextTint");
            contextTint = color.isEmpty() ? 0 : Color.parseColor(color);
            spaceId = source.getString("spaceId");
            spaceName = source.getString("spaceName");
            mark = new IdentityPresentation(source.getString("name"), source.getString("artwork"),
                    "", "", "", Color.parseColor(source.getString("tint")));
            initiallyVisible = source.getBoolean("visibleAtStart");
            canWrite = source.getBoolean("canWrite");
            needsReply = source.getBoolean("needsReply");
            pinned = source.getBoolean("pinned");
            muted = source.getBoolean("muted");
            unread = source.getInt("unread");
            order = source.getLong("order");
            JSONArray history = source.getJSONArray("messages");
            List<MessagingViews.Message> items = new ArrayList<>(history.length());
            for (int index = 0; index < history.length(); index++) {
                JSONObject entry = history.getJSONObject(index);
                items.add(new MessagingViews.Message(entry.getString("id"), entry.getString("text"),
                        entry.getString("title"), entry.getString("time"), entry.getString("date"),
                        entry.getString("sender"), entry.getString("forwardedFrom"), entry.getString("photo"),
                        entry.getBoolean("own")));
            }
            messages = Collections.unmodifiableList(items);
        }

        Thread(IdentityData.Profile person, String contextId) {
            id = person.id;
            kind = Kind.DIRECT;
            this.contextId = contextId;
            contextTint = PERSONAL.equals(contextId) ? 0 : person.presentation.tint;
            spaceId = "";
            spaceName = "";
            mark = person.presentation;
            initiallyVisible = true;
            canWrite = true;
            needsReply = false;
            pinned = false;
            muted = false;
            unread = 0;
            order = 0;
            messages = Collections.emptyList();
        }
    }

    static final class Story {
        final String id, publisher, contextId, image, time, text;
        final boolean space, seen;

        Story(JSONObject source) throws JSONException {
            id = source.getString("id");
            publisher = source.getString("publisher");
            contextId = source.getString("context");
            image = source.getString("image");
            time = source.getString("time");
            text = source.getString("text");
            space = source.getBoolean("space");
            seen = source.getBoolean("seen");
        }
    }

    static final class Tag {
        final String id;
        final String label;

        Tag(JSONObject source) throws JSONException {
            id = source.getString("id");
            label = source.getString("label");
        }
    }

    static final class Contact {
        final boolean online;
        final List<Tag> tags;

        Contact(JSONObject source) throws JSONException {
            online = source.getBoolean("online");
            JSONArray values = source.getJSONArray("tags");
            List<Tag> tags = new ArrayList<>(values.length());
            for (int index = 0; index < values.length(); index++) {
                tags.add(new Tag(values.getJSONObject(index)));
            }
            this.tags = Collections.unmodifiableList(tags);
        }

        boolean hasTag(String id) {
            for (Tag tag : tags) {
                if (tag.id.equals(id)) {
                    return true;
                }
            }
            return false;
        }

        private Contact() {
            online = false;
            tags = Collections.emptyList();
        }
    }

    private static final Contact OFFLINE = new Contact();
    private final Map<String, Thread> threads = new LinkedHashMap<>();
    private final Map<String, Contact> contacts = new LinkedHashMap<>();
    private final List<Story> stories = new ArrayList<>();

    static MessagingData load(Context context, String language) {
        String locale = "en".equals(language) ? "en" : "ru";
        try (InputStream input = context.getAssets().open("messaging/messages-" + locale + ".json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, read);
            }
            return new MessagingData(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)), locale);
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Cannot load bundled conversations for " + locale, error);
        }
    }

    private MessagingData(JSONObject source, String language) throws JSONException {
        if (source.getInt("schemaVersion") != 1 || !language.equals(source.getString("language"))) {
            throw new JSONException("Unsupported messaging fixtures");
        }
        JSONArray entries = source.getJSONArray("threads");
        for (int index = 0; index < entries.length(); index++) {
            Thread thread = new Thread(entries.getJSONObject(index));
            if (threads.put(thread.id, thread) != null) {
                throw new JSONException("Duplicate conversation " + thread.id);
            }
        }
        JSONArray storyRows = source.optJSONArray("stories");
        if (storyRows != null) {
            for (int index = 0; index < storyRows.length(); index++) {
                stories.add(new Story(storyRows.getJSONObject(index)));
            }
        }
        JSONObject contactDetails = source.getJSONObject("contacts");
        for (java.util.Iterator<String> keys = contactDetails.keys(); keys.hasNext(); ) {
            String id = keys.next();
            contacts.put(id, new Contact(contactDetails.getJSONObject(id)));
        }
    }

    Collection<Thread> threads() {
        return Collections.unmodifiableCollection(threads.values());
    }

    Thread thread(String id) {
        return threads.get(id);
    }

    List<Story> stories() {
        return Collections.unmodifiableList(stories);
    }

    Contact contact(String id) {
        return contacts.getOrDefault(id, OFFLINE);
    }
}
