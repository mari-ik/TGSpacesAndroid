package dev.enodia.spaces.demo;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

/** Text, audience and bundled attachments retained only for this demo process. */
final class PublicationDraft {
    enum Format {
        RECORD(R.string.compose_record, R.string.compose_record_hint),
        LONGREAD(R.string.compose_longread, R.string.compose_longread_hint),
        CHECKLIST(R.string.compose_checklist, R.string.compose_checklist_hint),
        POLL(R.string.compose_poll, R.string.compose_poll_hint),
        PERSPECTIVES(R.string.compose_perspectives, R.string.compose_perspectives_hint),
        SERIAL(R.string.compose_serial, R.string.compose_serial_hint),
        COLLECTION(R.string.compose_collection, R.string.compose_collection_hint),
        GUIDE(R.string.compose_guide, R.string.compose_guide_hint),
        EVENT(R.string.compose_event, R.string.compose_event_hint);

        final int label;
        final int hint;

        Format(int label, int hint) {
            this.label = label;
            this.hint = hint;
        }

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        boolean hasPages() {
            return this == LONGREAD || this == SERIAL || this == GUIDE;
        }

        int photoLimit() {
            return this == GUIDE || this == SERIAL ? 20 : 3;
        }
    }

    enum Audience {
        PUBLIC(R.string.compose_everyone), MEMBERS(R.string.compose_members), PRIVATE(R.string.compose_only_me);

        final int label;

        Audience(int label) {
            this.label = label;
        }

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    enum ListStyle {
        CHECKS(R.string.compose_checks), BULLETS(R.string.compose_bullets),
        NUMBERS(R.string.compose_numbers), LETTERS(R.string.compose_letters);

        final int label;

        ListStyle(int label) {
            this.label = label;
        }
    }

    enum Field { TITLE, SUBTITLE, BODY, ITEMS, FIRST_TITLE, FIRST_ARGUMENT, SECOND_TITLE, SECOND_ARGUMENT, LOCATION }

    static final class Source {
        final String id;
        final String name;
        final String contextId;
        final String artwork;
        final boolean space;
        final List<Audience> audiences;

        Source(String id, String name, String contextId, String artwork, boolean space, boolean publicWall) {
            this.id = id;
            this.name = name;
            this.contextId = contextId;
            this.artwork = artwork;
            this.space = space;
            Audience restricted = space ? Audience.MEMBERS : Audience.PRIVATE;
            audiences = publicWall ? Arrays.asList(Audience.PUBLIC, restricted) : Collections.singletonList(restricted);
        }
    }

    static final class CollectionItem {
        String title = "";
        String meta = "";
        String detail = "";
    }

    Format format = Format.RECORD;
    Audience audience;
    ListStyle listStyle = ListStyle.CHECKS;
    String sourceId;
    boolean sourceSpace;
    boolean recommended;
    boolean quote;
    int scrollPosition;
    LocalDate eventDate;
    LocalTime eventTime;
    final EnumMap<Field, String> fields = new EnumMap<>(Field.class);
    final List<CollectionItem> collection = new ArrayList<>(Arrays.asList(new CollectionItem(), new CollectionItem()));
    final List<String> photos = new ArrayList<>();

    PublicationDraft(Source source) {
        chooseSource(source);
    }

    void chooseSource(Source source) {
        sourceId = source.id;
        sourceSpace = source.space;
        audience = source.audiences.get(0);
        recommended = audience == Audience.PUBLIC;
    }

    boolean matches(Source source) {
        return sourceSpace == source.space && sourceId.equals(source.id);
    }

    void chooseAudience(Audience choice) {
        audience = choice;
        if (choice != Audience.PUBLIC) {
            recommended = false;
        }
    }

    String value(Field field) {
        return fields.getOrDefault(field, "");
    }

    private String copy(Field field) {
        return value(field).trim();
    }

    private List<String> items() {
        return nonemptyPieces(copy(Field.ITEMS), "\\R", 30);
    }

    private List<String> pages() {
        return nonemptyPieces(copy(Field.BODY), "\\R[^\\S\\r\\n]*---[^\\S\\r\\n]*\\R", 20);
    }

    private static List<String> nonemptyPieces(String value, String separator, int limit) {
        List<String> pieces = new ArrayList<>();
        for (String piece : value.split(separator)) {
            String text = piece.trim();
            if (!text.isEmpty()) {
                pieces.add(text);
                if (pieces.size() == limit) {
                    break;
                }
            }
        }
        return pieces;
    }

    int error(Source source) {
        if (source == null || !matches(source) || !source.audiences.contains(audience)) {
            return R.string.compose_error_audience;
        }
        if (photos.size() > format.photoLimit()) {
            return R.string.compose_error_photo_limit;
        }
        if (format != Format.RECORD && copy(Field.TITLE).isEmpty()) {
            return R.string.compose_error_title;
        }
        switch (format) {
            case RECORD:
                if (copy(Field.TITLE).isEmpty() && copy(Field.BODY).isEmpty()) {
                    return quote ? R.string.compose_error_quote : photos.isEmpty() ? R.string.compose_error_record : 0;
                }
                return 0;
            case CHECKLIST:
                return items().isEmpty() ? R.string.compose_error_list : 0;
            case POLL:
                return items().size() < 2 ? R.string.compose_error_poll : 0;
            case PERSPECTIVES:
                return copy(Field.FIRST_TITLE).isEmpty() || copy(Field.FIRST_ARGUMENT).isEmpty()
                        || copy(Field.SECOND_TITLE).isEmpty() || copy(Field.SECOND_ARGUMENT).isEmpty()
                        ? R.string.compose_error_perspectives : 0;
            case COLLECTION:
                if (collection.size() < 2) {
                    return R.string.compose_error_collection;
                }
                for (CollectionItem item : collection) {
                    if (item.title.trim().isEmpty() || item.detail.trim().isEmpty()) {
                        return R.string.compose_error_collection;
                    }
                }
                return 0;
            case EVENT:
                if (eventDate == null || eventTime == null) {
                    return R.string.compose_error_date;
                }
                return copy(Field.LOCATION).isEmpty() || copy(Field.BODY).isEmpty()
                        ? R.string.compose_error_event : 0;
            default:
                return pages().isEmpty() ? R.string.compose_error_body : 0;
        }
    }

    FeedData.Post toPost(Context context, String id, Source source) {
        try {
            String title = copy(Field.TITLE);
            String subtitle = copy(Field.SUBTITLE);
            String body = copy(Field.BODY);
            if (title.isEmpty()) {
                String line = body.split("\\R", 2)[0];
                title = line.isEmpty() ? context.getString(R.string.compose_photos)
                        : line.substring(0, line.offsetByCodePoints(0, Math.min(80, line.codePointCount(0, line.length()))));
            }
            String cover = photos.isEmpty() ? "" : photos.get(0);
            JSONObject first = slide(context.getString(R.string.compose_start), title,
                    format == Format.RECORD ? body : join(subtitle, body), cover);
            JSONArray slides = new JSONArray();
            if (format != Format.SERIAL) {
                slides.put(first);
            }
            JSONObject content = new JSONObject().put("format", format.key()).put("title", title).put("cover", cover)
                    .put("type", context.getString(format.label)).put("slides", slides);
            String summary = body;
            switch (format) {
                case RECORD:
                    content.put("presentation", quote ? "quote" : "plain");
                    break;
                case CHECKLIST:
                    List<String> items = items();
                    first.put("items", new JSONArray(items));
                    content.put("listStyle", listStyle.name().toLowerCase(Locale.ROOT));
                    summary = join(first.getString("body"), String.join("\n", items));
                    break;
                case POLL:
                    JSONArray options = new JSONArray();
                    List<String> choices = items();
                    for (String choice : choices.subList(0, Math.min(8, choices.size()))) {
                        options.put(new JSONObject().put("text", choice).put("votes", 0));
                    }
                    first.put("choices", options);
                    summary = join(first.getString("body"), String.join("\n", choices));
                    break;
                case PERSPECTIVES:
                    slides.put(slide(context.getString(R.string.compose_first), copy(Field.FIRST_TITLE),
                            copy(Field.FIRST_ARGUMENT), ""));
                    slides.put(slide(context.getString(R.string.compose_second), copy(Field.SECOND_TITLE),
                            copy(Field.SECOND_ARGUMENT), ""));
                    content.put("perspectiveVotes", new JSONArray().put(0).put(0));
                    summary = join(first.getString("body"), copy(Field.FIRST_TITLE), copy(Field.FIRST_ARGUMENT),
                            copy(Field.SECOND_TITLE), copy(Field.SECOND_ARGUMENT));
                    break;
                case COLLECTION:
                    JSONArray books = new JSONArray();
                    List<String> entries = new ArrayList<>();
                    for (CollectionItem item : collection) {
                        String itemTitle = item.title.trim();
                        String meta = item.meta.trim();
                        String detail = item.detail.trim();
                        books.put(new JSONObject().put("title", itemTitle).put("meta", meta)
                                .put("description", detail).put("image", cover));
                        slides.put(slide(itemTitle, itemTitle, join(meta, detail), cover));
                        entries.add(join(itemTitle, meta, detail));
                    }
                    first.put("books", books);
                    summary = join(first.getString("body"), String.join("\n\n", entries));
                    break;
                case EVENT:
                    first.put("body", body).put("subtitle", subtitle);
                    content.put("event", new JSONObject().put("date", eventDate.atTime(eventTime).toString())
                            .put("location", copy(Field.LOCATION)));
                    summary = join(subtitle, body);
                    break;
                default:
                    first.put("body", subtitle);
                    List<String> pages = pages();
                    int label = format == Format.GUIDE ? R.string.compose_step
                            : format == Format.SERIAL ? R.string.compose_episode : R.string.compose_page;
                    for (int index = 0; index < pages.size(); index++) {
                        String part = pages.get(index);
                        String[] lines = part.split("\\R", 2);
                        String heading = lines.length > 1 ? lines[0]
                                : index == 0 ? title : context.getString(R.string.compose_continuation);
                        String image = format != Format.LONGREAD && index < photos.size() ? photos.get(index) : "";
                        slides.put(slide(context.getString(label, index + 1), heading,
                                lines.length > 1 ? lines[1].trim() : part, image));
                    }
                    summary = join(subtitle, body);
                    break;
            }
            JSONObject metadata = new JSONObject().put("sourceKind", source.space ? "space" : "profile")
                    .put("sourceId", source.id).put("sourceName", source.name).put("audience", audience.key())
                    .put("text", join(title, summary));
            return new FeedData.Post(new JSONObject().put("id", id).put("author", source.id)
                    .put("roleId", source.contextId).put("time", context.getString(R.string.identity_profile_just_now))
                    .put("images", new JSONArray(photos)).put("short", content).put("text", summary)
                    .put("metadata", metadata), true);
        } catch (JSONException invalid) {
            throw new IllegalStateException("Cannot create local publication", invalid);
        }
    }

    private static JSONObject slide(String label, String title, String body, String cover) throws JSONException {
        return new JSONObject().put("label", label).put("title", title).put("body", body).put("cover", cover);
    }

    private static String join(String... values) {
        List<String> nonempty = new ArrayList<>();
        for (String value : values) {
            if (!value.isEmpty()) {
                nonempty.add(value);
            }
        }
        return String.join("\n\n", nonempty);
    }
}
