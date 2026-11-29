package dev.enodia.spaces.demo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.enodia.spaces.ui.messaging.MessagingViews;

/** Mutable demo state retained through activity recreation. */
final class MessagingSession {
    enum Folder { ALL, UNREAD, DIRECT, GROUP, CHANNEL }
    enum Grouping { NONE, LETTER, TAG }

    Folder folder = Folder.ALL;
    Grouping grouping = Grouping.NONE;
    String chatQuery = "";
    String contactQuery = "";
    String contactsTag = "";
    boolean mainOnly;
    boolean awaitingReply;
    boolean contactsOnline;
    String contactsProfile = "";
    final Set<String> spaces = new LinkedHashSet<>();

    private final Map<String, String> newContacts = new LinkedHashMap<>();
    final Map<String, String> addedContacts = new LinkedHashMap<>();
    private final Map<String, String> drafts = new HashMap<>();
    private final Map<String, Integer> offsets = new HashMap<>();
    private final Map<String, List<MessagingViews.Message>> appended = new HashMap<>();
    private final Map<String, Long> updatedAt = new HashMap<>();
    private final Map<String, Boolean> mutedRooms = new HashMap<>();
    private final Set<String> read = new HashSet<>();
    private final Set<String> seenStories = new HashSet<>();
    String storyId;
    boolean spaceStory;

    boolean storySeen(MessagingData.Story story) {
        return story.seen || seenStories.contains(story.id);
    }

    void viewStory(MessagingData.Story story) {
        seenStories.add(story.id);
        storyId = story.id;
        spaceStory = story.space;
    }
    private int nextId;

    void startConversation(String contactId, String contextId) {
        newContacts.putIfAbsent(contactId, contextId);
    }

    Map<String, String> newContacts() {
        return Collections.unmodifiableMap(newContacts);
    }

    int unread(MessagingData.Thread thread) {
        return read.contains(thread.id) ? 0 : thread.unread;
    }

    void markRead(MessagingData.Thread thread) {
        read.add(thread.id);
    }

    boolean isMuted(MessagingData.Thread thread) {
        return mutedRooms.getOrDefault(thread.id, thread.muted);
    }

    void toggleMuted(MessagingData.Thread thread) {
        mutedRooms.put(thread.id, !isMuted(thread));
    }

    boolean awaitsReply(MessagingData.Thread thread) {
        return thread.needsReply && !appended.containsKey(thread.id);
    }

    List<MessagingViews.Message> history(MessagingData.Thread thread) {
        List<MessagingViews.Message> extra = appended.get(thread.id);
        if (extra == null) {
            return thread.messages;
        }
        List<MessagingViews.Message> result = new ArrayList<>(thread.messages);
        result.addAll(extra);
        return result;
    }

    MessagingViews.Message latestMessage(MessagingData.Thread thread) {
        List<MessagingViews.Message> extra = appended.get(thread.id);
        List<MessagingViews.Message> recent = extra == null ? thread.messages : extra;
        return recent.isEmpty() ? null : recent.get(recent.size() - 1);
    }

    long lastActivity(MessagingData.Thread thread) {
        return updatedAt.getOrDefault(thread.id, thread.order);
    }

    String draft(String threadId) {
        return drafts.getOrDefault(threadId, "");
    }

    void updateDraft(String threadId, String value) {
        if (value.isEmpty()) {
            drafts.remove(threadId);
        } else {
            drafts.put(threadId, value);
        }
    }

    MessagingViews.Message append(MessagingData.Thread thread, String body, String formattedTime, long now) {
        String text = body.trim();
        if (!thread.canWrite || text.isEmpty()) {
            return null;
        }
        MessagingViews.Message message = new MessagingViews.Message("local-" + (++nextId), text,
                "", formattedTime, "", "", "", "", true);
        appended.computeIfAbsent(thread.id, key -> new ArrayList<>()).add(message);
        updatedAt.put(thread.id, now);
        drafts.remove(thread.id);
        return message;
    }

    void forward(MessagingData.Thread thread, FeedData.Post post, String time, long now) {
        if (!thread.canWrite || thread.kind == MessagingData.Kind.CHANNEL) {
            return;
        }
        String text = post.fullText.isEmpty() ? post.title : post.fullText;
        int end = text.offsetByCodePoints(0, Math.min(4000, text.codePointCount(0, text.length())));
        MessagingViews.Message copy = new MessagingViews.Message("local-" + (++nextId),
                text.substring(0, end), "", time, "", "", post.sourceName, post.cover, true, post.id);
        appended.computeIfAbsent(thread.id, key -> new ArrayList<>()).add(copy);
        updatedAt.put(thread.id, now);
    }

    int offset(String key, int defaultValue) {
        return offsets.getOrDefault(key, defaultValue);
    }

    void rememberOffset(String key, int offset) {
        offsets.put(key, offset);
    }
}
