package dev.enodia.spaces.demo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** One local Saved Messages library shared by the main profile and subprofiles. */
final class SavedSession {
    enum Source { CHAT, POST, NOTE }
    enum Mode { ALL, LISTS }
    enum MaterialType { ALL, NOTES, CHECKLISTS, POSTS, MEDIA, FILES, LINKS, ARCHIVE }
    enum ListIcon { FOLDER, BOOK, COMPASS, IDEA, HEART, WORK }

    static final class Reference {
        final Source source;
        final String containerId;
        final String itemId;

        Reference(Source source, String containerId, String itemId) {
            this.source = Objects.requireNonNull(source);
            this.containerId = Objects.requireNonNull(containerId);
            this.itemId = Objects.requireNonNull(itemId);
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Reference)) {
                return false;
            }
            Reference item = (Reference) other;
            return source == item.source && containerId.equals(item.containerId) && itemId.equals(item.itemId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(source, containerId, itemId);
        }
    }

    static final class Item {
        final Reference reference;
        final String title;
        final String body;
        private final Set<String> lists = new LinkedHashSet<>();

        Item(Reference reference, String title, String body) {
            this.reference = reference;
            this.title = title;
            this.body = body;
        }

        Set<String> lists() {
            return Collections.unmodifiableSet(lists);
        }
    }

    static final class UserList {
        final String id;
        final String name;
        final String mark;
        final ListIcon icon;
        final int color;

        UserList(String id, String name, String mark, ListIcon icon, int color) {
            this.id = id;
            this.name = name;
            this.mark = mark;
            this.icon = icon;
            this.color = color;
        }
    }

    private final Map<Reference, Item> items = new LinkedHashMap<>();
    private final Map<String, UserList> newLists = new LinkedHashMap<>();
    private final Map<String, UserList> updatedLists = new LinkedHashMap<>();
    private final Map<String, FeedData.SavedChecklist> savedChecklists = new LinkedHashMap<>();
    private final Map<String, Set<Integer>> checklistChanges = new LinkedHashMap<>();
    private int nextList = 1;
    MaterialType type = MaterialType.ALL;
    Mode mode = Mode.ALL;
    String activeList;
    String query = "";

    Item save(Reference reference, String title, String body) {
        return items.computeIfAbsent(reference, key -> new Item(reference, title, body));
    }

    Item find(Reference reference) {
        return items.get(reference);
    }

    boolean contains(Reference reference) {
        return items.containsKey(reference);
    }

    boolean remove(Reference reference) {
        return items.remove(reference) != null;
    }

    void assign(Reference reference, String listId, boolean included) {
        Objects.requireNonNull(listId);
        Item item = items.get(reference);
        if (item == null) {
            throw new IllegalArgumentException("Save the item before assigning it to a list");
        }
        if (included) {
            item.lists.add(listId);
        } else {
            item.lists.remove(listId);
        }
    }

    List<Item> items(String listId) {
        List<Item> visible = new ArrayList<>();
        for (Item item : items.values()) {
            if (listId == null || item.lists.contains(listId)) {
                visible.add(item);
            }
        }
        Collections.reverse(visible);
        return visible;
    }

    UserList createList(String name, String mark, ListIcon icon, int color) {
        String label = name.trim();
        if (label.isEmpty()) {
            throw new IllegalArgumentException("A list needs a name");
        }
        String id = "session-list-" + nextList++;
        UserList list = new UserList(id, label, mark, icon, color);
        newLists.put(id, list);
        return list;
    }

    UserList listAppearance(UserList original) {
        return updatedLists.getOrDefault(original.id, original);
    }

    String listName(String id, String defaultName) {
        UserList current = updatedLists.get(id);
        return current == null ? defaultName : current.name;
    }

    void updateList(UserList current, String name, String mark, ListIcon icon, int color) {
        UserList updated = new UserList(current.id, name, mark, icon, color);
        if (newLists.containsKey(current.id)) {
            newLists.put(current.id, updated);
        } else {
            updatedLists.put(current.id, updated);
        }
    }

    boolean saveChecklist(String postId, String title, List<String> lines) {
        if (savedChecklists.containsKey(postId)) {
            return false;
        }
        savedChecklists.put(postId, new FeedData.SavedChecklist("from-live:" + postId, title, lines));
        return true;
    }

    List<FeedData.SavedChecklist> checklists() {
        List<FeedData.SavedChecklist> newestFirst = new ArrayList<>(savedChecklists.values());
        Collections.reverse(newestFirst);
        return newestFirst;
    }

    boolean checklistDone(FeedData.SavedChecklist list, int index) {
        Set<Integer> changes = checklistChanges.get(list.id);
        return list.items.get(index).done ^ (changes != null && changes.contains(index));
    }

    void updateChecklist(FeedData.SavedChecklist list, int index, boolean checked) {
        Set<Integer> changes = checklistChanges.computeIfAbsent(list.id, ignored -> new LinkedHashSet<>());
        if (list.items.get(index).done == checked) {
            changes.remove(index);
        } else {
            changes.add(index);
        }
    }

    List<UserList> createdLists() {
        return new ArrayList<>(newLists.values());
    }
}
