package dev.enodia.spaces.demo;

import android.content.Context;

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

final class FeedData {
    static final class Post {
        final String id;
        final String format;
        final String type;
        final String title;
        final String byline;
        final String cover;
        final List<String> photos;
        final String summary;
        final String context;
        final String time;
        final String fullText;
        final String sourceKind;
        final String sourceId;
        final String sourceName;
        final String audience;
        final int likes;
        final boolean liked;
        final String views;
        final List<Slide> slides;
        final List<Comment> comments;
        final List<Choice> perspectives;
        final String eventWhen;
        final String eventWhere;
        final String eventZone;
        final int pollVotes;
        final String duration;
        final String listStyle;
        final String presentation;

        Post(JSONObject source, boolean isWall) throws JSONException {
            id = source.getString("id");
            JSONObject body = isWall ? source.optJSONObject("short") : source;
            if (body == null) {
                body = new JSONObject();
            }
            format = body.optString("format", "record");
            type = body.optString("type");
            duration = body.optString("duration");
            listStyle = body.optString("listStyle");
            presentation = body.optString("presentation");
            summary = source.optString(isWall ? "text" : "subtitle");
            title = body.optString("title", summary);
            byline = source.optString("author", source.optString("publisher"));
            context = source.optString(isWall ? "roleId" : "spaceId");
            JSONObject metadata = source.optJSONObject("metadata");
            if (metadata == null) {
                metadata = new JSONObject();
            }
            time = metadata.optString("time", source.optString("time"));
            photos = values(source.optJSONArray("images"));
            String specifiedCover = body.optString("cover");
            cover = specifiedCover.isEmpty() && !photos.isEmpty() ? photos.get(0) : specifiedCover;
            fullText = metadata.optString("text", summary);
            sourceKind = metadata.optString("sourceKind");
            sourceId = metadata.optString("sourceId");
            sourceName = metadata.optString("sourceName");
            audience = metadata.optString("audience", "public");
            likes = metadata.optInt("likes", source.optInt("likes"));
            liked = metadata.optBoolean("liked", source.optBoolean("liked"));
            views = metadata.optString("views", source.optString("views"));
            List<Slide> pages = list(body.optJSONArray("slides"), Slide::new);
            slides = pages.isEmpty()
                    ? Collections.singletonList(new Slide(title, summary, cover)) : pages;
            JSONArray knownComments = metadata.optJSONArray("comments");
            comments = list(knownComments == null
                    ? source.optJSONArray(isWall ? "comments" : "demoComments") : knownComments, Comment::new);
            JSONArray counts = body.optJSONArray("perspectiveVotes");
            if (counts != null && counts.length() == 2 && slides.size() == 3) {
                List<Choice> alternatives = new ArrayList<>(2);
                for (int index = 0; index < 2; index++) {
                    alternatives.add(new Choice(slides.get(index + 1).title, counts.getInt(index)));
                }
                perspectives = Collections.unmodifiableList(alternatives);
            } else {
                perspectives = Collections.emptyList();
            }
            JSONObject event = body.optJSONObject("event");
            eventWhen = event == null ? "" : event.optString("date");
            eventWhere = event == null ? "" : event.optString("location");
            eventZone = event == null ? "" : event.optString("timeZone");
            pollVotes = body.optInt("votes");
        }
    }

    static final class Slide {
        final String label;
        final String format;
        final String argument;
        final String title;
        final String body;
        final String cover;
        final String quote;
        final String detail;
        final String subtitle;
        final String usage;
        final String readingTime;
        final List<String> items;
        final List<Choice> choices;
        final List<Book> books;
        final List<Section> sections;
        final List<Point> points;
        final List<String> sources;

        Slide(JSONObject json) throws JSONException {
            label = json.optString("label");
            format = json.optString("format");
            argument = json.optString("argument");
            title = json.optString("title");
            body = json.optString("body");
            cover = json.optString("cover");
            quote = json.optString("quote");
            detail = json.optString("detail");
            subtitle = json.optString("subtitle");
            usage = json.optString("usage");
            readingTime = json.optString("readingTime");
            items = values(json.optJSONArray("items"));
            choices = list(json.optJSONArray("choices"), Choice::new);
            books = list(json.optJSONArray("books"), Book::new);
            sections = list(json.optJSONArray("sections"), Section::new);
            points = list(json.optJSONArray("points"), Point::new);
            sources = list(json.optJSONArray("sources"), item -> item.optString("title"));
        }

        Slide(String title, String body, String cover) {
            this.title = title;
            this.body = body;
            this.cover = cover;
            label = format = argument = quote = detail = subtitle = usage = readingTime = "";
            items = Collections.emptyList();
            choices = Collections.emptyList();
            books = Collections.emptyList();
            sections = Collections.emptyList();
            points = Collections.emptyList();
            sources = Collections.emptyList();
        }
    }

    static final class Point {
        final String icon;
        final String label;
        final String text;

        Point(JSONObject source) {
            icon = source.optString("icon");
            label = source.optString("label");
            text = source.optString("text");
        }
    }

    static final class Section {
        final String title;
        final String text;

        Section(JSONObject item) {
            title = item.optString("title");
            text = item.optString("text");
        }
    }

    static final class Choice {
        final String label;
        final int votes;

        Choice(JSONObject json) {
            this(json.optString("text"), json.optInt("votes"));
        }

        Choice(String label, int votes) {
            this.label = label;
            this.votes = votes;
        }
    }

    static final class Book {
        final String title;
        final String meta;
        final String description;
        final String image;

        Book(JSONObject json) {
            title = json.optString("title");
            meta = json.optString("meta");
            description = json.optString("description");
            image = json.optString("image");
        }
    }

    static final class Comment {
        final String name;
        final String text;
        final String authorId;
        final String time;
        final boolean own;

        Comment(JSONObject json) {
            this(json.optString("authorId"), json.optString("name"), json.optString("text"),
                    json.optString("time"), json.optBoolean("own"));
        }

        Comment(String authorId, String name, String text, String time, boolean own) {
            this.authorId = authorId;
            this.name = name;
            this.text = text;
            this.time = time;
            this.own = own;
        }
    }

    static final class Collection {
        final String id;
        final String name;
        final String image;

        Collection(JSONObject json) throws JSONException {
            id = json.getString("id");
            name = json.getString("name");
            image = json.optString("image");
        }
    }

    static final class Note {
        final String id;
        final String title;
        final String text;
        final String listId;
        final String updated;

        Note(JSONObject json) throws JSONException {
            id = json.getString("id");
            title = json.getString("title");
            text = json.getString("text");
            listId = json.optString("collectionId");
            updated = json.optString("updated");
        }
    }

    static final class SavedChecklist {
        static final class Item {
            final String text;
            final boolean done;

            Item(JSONObject source) {
                this(source.optString("text"), source.optBoolean("done"));
            }

            Item(String text, boolean done) {
                this.text = text;
                this.done = done;
            }
        }

        final String id;
        final String title;
        final String listId;
        final List<Item> items;

        SavedChecklist(String id, String title, List<String> lines) {
            this.id = id;
            this.title = title;
            listId = "";
            List<Item> entries = new ArrayList<>(lines.size());
            for (String line : lines) {
                entries.add(new Item(line, false));
            }
            items = Collections.unmodifiableList(entries);
        }

        SavedChecklist(JSONObject source) throws JSONException {
            id = source.getString("id");
            title = source.getString("title");
            listId = source.optString("collectionId");
            items = list(source.optJSONArray("items"), Item::new);
        }
    }

    final List<Post> live;
    final List<Post> wall;
    final List<Post> spacePosts;
    final List<Collection> collections;
    final List<Note> notes;
    final List<SavedChecklist> savedChecklists;
    private final Map<String, Post> byId = new LinkedHashMap<>();
    private final List<Post> localPosts = new ArrayList<>();

    static FeedData load(Context context, String language) {
        String locale = "en".equals(language) ? "en" : "ru";
        try (InputStream input = context.getAssets().open("feed/feed-" + locale + ".json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            return new FeedData(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)), locale);
        } catch (IOException | JSONException error) {
            throw new IllegalStateException("Bundled Feed data is invalid for " + locale, error);
        }
    }

    private FeedData(JSONObject root, String language) throws JSONException {
        if (root.getInt("schemaVersion") != 1 || !language.equals(root.getString("language"))) {
            throw new JSONException("Unsupported Feed fixture");
        }
        live = new ArrayList<>(list(root.getJSONArray("live"), json -> new Post(json, false)));
        wall = new ArrayList<>(list(root.getJSONArray("wall"), json -> new Post(json, true)));
        spacePosts = new ArrayList<>(list(root.optJSONArray("spaces"), json -> new Post(json, true)));
        collections = list(root.getJSONArray("collections"), Collection::new);
        notes = list(root.getJSONArray("notes"), Note::new);
        savedChecklists = list(root.optJSONArray("savedChecklists"), SavedChecklist::new);
        for (Post post : wall) {
            byId.put(post.id, post);
        }
        for (Post post : spacePosts) {
            byId.put(post.id, post);
        }
        for (Post post : live) {
            byId.put(post.id, post);
        }
    }

    Post post(String id) {
        return byId.get(id);
    }

    void addPublished(Post post, boolean recommended) {
        byId.put(post.id, post);
        localPosts.add(0, post);
        ("space".equals(post.sourceKind) ? spacePosts : wall).add(0, post);
        if (recommended && "public".equals(post.audience)) {
            int position = 0;
            while (position < live.size() && "update".equals(live.get(position).format)) {
                position++;
            }
            live.add(position, post);
        }
    }

    List<Post> localPosts() {
        return Collections.unmodifiableList(localPosts);
    }

    List<Post> inSpace(String spaceId) {
        List<Post> posts = new ArrayList<>();
        for (Post post : spacePosts) {
            if (spaceId.equals(post.sourceId)) {
                posts.add(post);
            }
        }
        return posts;
    }

    private interface Parser<T> {
        T parse(JSONObject item) throws JSONException;
    }

    private static <T> List<T> list(JSONArray source, Parser<T> parser) throws JSONException {
        if (source == null) {
            return Collections.emptyList();
        }
        List<T> items = new ArrayList<>(source.length());
        for (int index = 0; index < source.length(); index++) {
            items.add(parser.parse(source.getJSONObject(index)));
        }
        return Collections.unmodifiableList(items);
    }

    private static List<String> values(JSONArray array) throws JSONException {
        if (array == null) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>(array.length());
        for (int index = 0; index < array.length(); index++) {
            Object item = array.get(index);
            if (item instanceof String) {
                result.add((String) item);
            } else if (item instanceof JSONObject) {
                JSONObject row = (JSONObject) item;
                result.add(row.optString("text", row.optString("title")));
            }
        }
        return Collections.unmodifiableList(result);
    }
}
