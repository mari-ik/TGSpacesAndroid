package dev.enodia.spaces.ui.gifts;

public final class GiftItem {
    private final String id;
    private final String title;
    private final String author;

    public GiftItem(String id, CharSequence title, CharSequence author) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Gift ID is required");
        }
        this.id = id;
        this.title = title == null ? "" : title.toString();
        this.author = author == null ? "" : author.toString();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }
}
