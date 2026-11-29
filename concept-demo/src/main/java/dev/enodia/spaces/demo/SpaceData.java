package dev.enodia.spaces.demo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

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
import java.util.List;
import java.util.Map;

final class SpaceData {
    private final Map<String, Space> spaces;

    static SpaceData load(Context context, String language) {
        String locale = "en".equals(language) ? "en" : "ru";
        try (InputStream in = context.getAssets().open("spaces/spaces-" + locale + ".json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int count;
            while ((count = in.read(chunk)) != -1) {
                bytes.write(chunk, 0, count);
            }
            return new SpaceData(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)), locale);
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Invalid bundled Spaces data for " + locale, error);
        }
    }

    private SpaceData(JSONObject source, String language) throws JSONException {
        if (source.getInt("schemaVersion") != 1 || !language.equals(source.getString("language"))) {
            throw new JSONException("Unsupported Spaces fixture version or locale");
        }
        Map<String, Space> entries = new LinkedHashMap<>();
        for (Space space : objects(source, "spaces", Space::new)) {
            if (entries.put(space.id, space) != null) {
                throw new JSONException("Duplicate space: " + space.id);
            }
        }
        spaces = Collections.unmodifiableMap(entries);
    }

    List<Space> all() {
        return new ArrayList<>(spaces.values());
    }

    Space findSpace(String id) {
        return spaces.get(id);
    }

    Space space(String id) {
        Space found = findSpace(id);
        if (found == null) {
            throw new IllegalArgumentException("Unknown space: " + id);
        }
        return found;
    }

    static final class Space {
        final String id, membership, role, roleId, identityName, members, logo, contactId;
        final boolean contactIsSelf, hasAssistant;
        final int background;
        String name, description, about, chatPalette;
        boolean isPublic, headerPattern;
        int accent, strongAccent, gradientStart, gradientEnd;
        Bitmap logoImage, cardImage;
        final SpaceSession.Mode initialMode;
        final List<String> initiallyFollowed, tags, hiddenBlocks, media;
        final List<Folder> folders;
        final List<Room> rooms;
        final List<Post> posts;
        final List<Material> materials;
        final List<Fact> facts;
        final List<Link> links;
        final List<Person> people;

        Space(JSONObject item) throws JSONException {
            id = item.getString("id");
            name = item.getString("name");
            description = item.getString("description");
            about = item.getString("about");
            membership = item.getString("membership");
            role = item.getString("role");
            roleId = item.getString("roleId");
            identityName = item.getString("identityName");
            members = item.getString("members");
            isPublic = item.getBoolean("isPublic");
            logo = item.getString("logo");
            contactId = item.getString("contactId");
            contactIsSelf = item.getBoolean("contactIsSelf");
            hasAssistant = item.getBoolean("hasAssistant");
            List<String> colors = strings(item, "colors");
            background = Color.parseColor(colors.get(0));
            accent = Color.parseColor(colors.get(1));
            gradientStart = Color.parseColor(colors.get(2));
            gradientEnd = Color.parseColor(colors.get(3));
            strongAccent = item.has("strongAccent") ? Color.parseColor(item.getString("strongAccent")) : gradientEnd;
            headerPattern = item.optBoolean("headerPattern");
            chatPalette = item.optString("chatPalette", "sand");
            JSONObject following = item.getJSONObject("following");
            initialMode = SpaceSession.Mode.fromKey(following.getString("mode"));
            initiallyFollowed = strings(following, "ids");
            folders = objects(item, "folders", Folder::new);
            rooms = objects(item, "rooms", Room::new);
            posts = objects(item, "posts", Post::new);
            materials = objects(item, "materials", Material::new);
            facts = objects(item, "facts", Fact::new);
            links = objects(item, "links", Link::new);
            people = objects(item, "people", Person::new);
            tags = strings(item, "tags");
            media = strings(item, "media");
            hiddenBlocks = strings(item, "hiddenBlocks");
        }

        boolean owns() {
            return "owner".equals(membership);
        }

        long lastActivity() {
            long last = 0;
            for (Room room : rooms) {
                last = Math.max(last, room.order);
            }
            return last;
        }

        String section(Room room) {
            for (Folder folder : folders) {
                if (room.folderIds.contains(folder.id)) {
                    return folder.name;
                }
            }
            return "";
        }
    }

    static final class Folder {
        final String id, name, parentId;
        final boolean collapsed;

        Folder(JSONObject item) throws JSONException {
            id = item.getString("id");
            name = item.getString("name");
            parentId = item.getString("parentId");
            collapsed = item.getBoolean("collapsed");
        }
    }

    static final class Room {
        final String id, name, kind, summary, icon;
        final List<String> folderIds;
        final int unread;
        final long order;
        final boolean memberReadable, publicReadable, written;

        Room(JSONObject item) throws JSONException {
            id = item.getString("id");
            name = item.getString("name");
            kind = item.getString("kind");
            summary = item.getString("summary");
            icon = item.optString("icon");
            folderIds = strings(item, "folderIds");
            unread = item.getInt("unread");
            order = item.getLong("order");
            memberReadable = item.getBoolean("memberReadable");
            publicReadable = item.getBoolean("publicReadable");
            written = item.getBoolean("written");
        }
    }

    static final class Post {
        final String id, title, text, format, time, cover;
        final boolean membersOnly;

        Post(JSONObject item) throws JSONException {
            id = item.getString("id");
            title = item.getString("title");
            text = item.getString("text");
            format = item.getString("format");
            time = item.getString("time");
            cover = item.getString("cover");
            membersOnly = item.getBoolean("membersOnly");
        }
    }

    static final class Material {
        final String id, title, kind, content;
        final boolean pinned;
        final List<ChecklistItem> items;

        Material(JSONObject item) throws JSONException {
            id = item.getString("id");
            title = item.getString("title");
            kind = item.getString("kind");
            content = item.getString("content");
            pinned = item.getBoolean("pinned");
            items = objects(item, "items", ChecklistItem::new);
        }
    }

    static final class ChecklistItem {
        final String text;
        final boolean done;

        ChecklistItem(JSONObject item) throws JSONException {
            text = item.getString("text");
            done = item.getBoolean("done");
        }
    }

    static final class Fact {
        final String label, value;

        Fact(JSONObject item) throws JSONException {
            label = item.getString("label");
            value = item.getString("value");
        }
    }

    static final class Link {
        final String title, url;

        Link(JSONObject item) throws JSONException {
            title = item.getString("title");
            url = item.getString("url");
        }
    }

    static final class Person {
        final String id, name, occupation, role;

        Person(JSONObject item) throws JSONException {
            id = item.getString("id");
            name = item.getString("name");
            occupation = item.getString("occupation");
            role = item.getString("role");
        }
    }

    private interface Reader<T> {
        T parse(JSONObject source) throws JSONException;
    }

    private static <T> List<T> objects(JSONObject source, String key, Reader<T> reader) throws JSONException {
        JSONArray json = source.getJSONArray(key);
        List<T> result = new ArrayList<>(json.length());
        for (int i = 0; i < json.length(); i++) {
            result.add(reader.parse(json.getJSONObject(i)));
        }
        return Collections.unmodifiableList(result);
    }

    private static List<String> strings(JSONObject source, String key) throws JSONException {
        JSONArray json = source.getJSONArray(key);
        List<String> result = new ArrayList<>(json.length());
        for (int i = 0; i < json.length(); i++) {
            result.add(json.getString(i));
        }
        return Collections.unmodifiableList(result);
    }
}
