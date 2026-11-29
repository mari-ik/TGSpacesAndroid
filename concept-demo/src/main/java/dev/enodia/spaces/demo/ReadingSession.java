package dev.enodia.spaces.demo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ReadingSession {
    static final class PhotoPreview {
        final String title;
        final String resourceKey;

        PhotoPreview(String title, String resourceKey) {
            this.title = title;
            this.resourceKey = resourceKey;
        }
    }

    PhotoPreview photo;
    private final Map<String, Integer> pages = new HashMap<>();
    private final Map<String, Integer> votes = new HashMap<>();
    private final Map<String, List<FeedData.Comment>> replies = new HashMap<>();
    private final Set<String> engaged = new HashSet<>();
    private final Map<String, Integer> offsets = new HashMap<>();
    private final Map<String, String> replyDrafts = new HashMap<>();
    private final Map<String, Boolean> likes = new HashMap<>();
    private String preview;
    private String livePost = "";
    private String liveFocusPost = "";
    private String liveFeedAnchor = "";
    private int liveFeedTop;

    String livePost() {
        return livePost;
    }

    void livePost(String id) {
        livePost = id;
    }

    String liveFocusPost() {
        return liveFocusPost;
    }

    void liveFocusPost(String id) {
        liveFocusPost = id;
    }

    String liveFeedAnchor() {
        return liveFeedAnchor;
    }

    int liveFeedTop() {
        return liveFeedTop;
    }

    void liveFeedPosition(String anchor, int top) {
        liveFeedAnchor = anchor;
        liveFeedTop = top;
    }

    int page(String id) {
        return pages.getOrDefault(id, 0);
    }

    void page(String id, int index) {
        pages.put(id, index);
    }

    int vote(String id) {
        return votes.getOrDefault(id, -1);
    }

    void vote(String id, int index) {
        votes.put(id, index);
    }

    boolean attending(String id) {
        return engaged.contains(id);
    }

    void toggleAttendance(String id) {
        if (!engaged.remove(id)) {
            engaged.add(id);
        }
    }

    List<FeedData.Comment> replies(String id) {
        return replies.getOrDefault(id, Collections.emptyList());
    }

    void reply(String id, String name, String message, String time) {
        replies.computeIfAbsent(id, key -> new ArrayList<>())
                .add(new FeedData.Comment("", name, message, time, true));
        replyDrafts.remove(id);
    }

    int commentCount(FeedData.Post post) {
        return post.comments.size() + replies(post.id).size();
    }

    boolean liked(FeedData.Post post) {
        return likes.getOrDefault(post.id, post.liked);
    }

    int likeCount(FeedData.Post post) {
        return Math.max(0, post.likes + (liked(post) ? 1 : 0) - (post.liked ? 1 : 0));
    }

    void toggleLike(FeedData.Post post) {
        likes.put(post.id, !liked(post));
    }

    String preview() {
        return preview;
    }

    void preview(String postId) {
        preview = postId;
    }

    String replyDraft(String id) {
        return replyDrafts.getOrDefault(id, "");
    }

    void replyDraft(String id, String text) {
        replyDrafts.put(id, text);
    }

    int offset(String route) {
        return offsets.getOrDefault(route, 0);
    }

    void offset(String route, int value) {
        offsets.put(route, value);
    }
}
