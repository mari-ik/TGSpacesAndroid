package dev.enodia.spaces.demo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

import dev.enodia.spaces.ui.gifts.GiftScreens.Placement;
import dev.enodia.spaces.ui.identity.IdentityPresentation;

/** Mutable profile actions for one demonstration process, retained on rotation. */
final class ProfileSession {
    enum Section { WALL, ABOUT, CAREER, SPACES, MEDIA, ASSISTANT }

    static final class Fields {
        final String name;
        final String occupation;
        final String bio;
        final String about;
        final String city;
        final String username;
        final String photo;
        final String website;
        final List<String> interests;

        Fields(String name, String occupation, String bio, String about, String city) {
            this(name, occupation, bio, about, city, "", "", "", Collections.emptyList());
        }

        Fields(String name, String occupation, String bio, String about, String city, String username,
               String photo, String website, List<String> interests) {
            this.name = name;
            this.occupation = occupation;
            this.bio = bio;
            this.about = about;
            this.city = city;
            this.username = username;
            this.photo = photo;
            this.website = website;
            this.interests = Collections.unmodifiableList(new ArrayList<>(interests));
        }
    }

    static final class MainProfileDraft {
        String name;
        String occupation;
        String bio;
        String about;
        String city;
        String username;
        String photo;
        String website;
        final Set<String> interests;

        MainProfileDraft(Fields fields) {
            name = fields.name;
            occupation = fields.occupation;
            bio = fields.bio;
            about = fields.about;
            city = fields.city;
            username = fields.username;
            photo = fields.photo;
            website = fields.website;
            interests = new LinkedHashSet<>(fields.interests);
        }

        Fields fields() {
            String handle = username.trim();
            if (handle.startsWith("@")) {
                handle = handle.substring(1);
            }
            return new Fields(name.trim(), occupation.trim(), bio.trim(), about.trim(), city.trim(),
                    handle, photo, website.trim(), new ArrayList<>(interests));
        }
    }

    MainProfileDraft mainProfileDraft;
    SubprofileEditor.Draft subprofileDraft;
    private final Map<String, IdentityData.Profile> localSubprofiles = new LinkedHashMap<>();
    private final Set<String> removedSubprofiles = new LinkedHashSet<>();
    private final Map<String, IdentityPresentation> subprofileAppearance = new HashMap<>();
    private long nextSubprofileId;
    String selectedId = "personal";
    final ReplyBots replyBots = new ReplyBots();
    String previewId;
    String pairedPreviewId;
    final Map<String, Section> sections = new HashMap<>();
    final Map<String, Integer> scroll = new HashMap<>();
    final Map<String, Integer> giftScroll = new HashMap<>();
    final Map<String, Integer> giftScreenScroll = new HashMap<>();

    /** One fixture-only auto-reply configuration for the whole demo account. */
    static final class ReplyBots {
        enum Mode { DISCONNECTED, ENABLED, PAUSED }

        private final Set<String> chats = new LinkedHashSet<>();
        private final Set<String> draft = new LinkedHashSet<>();
        private Mode mode = Mode.DISCONNECTED;
        private boolean needsChat;

        Mode mode() {
            return mode;
        }

        boolean selected(String id) {
            return draft.contains(id);
        }

        boolean needsChat() {
            return needsChat;
        }

        void begin() {
            draft.clear();
            draft.addAll(chats);
            needsChat = false;
        }

        void select(String chatId, boolean checked) {
            if (checked) {
                draft.add(chatId);
                needsChat = false;
            } else {
                draft.remove(chatId);
            }
        }

        void save(Set<String> eligibleChatIds) {
            draft.retainAll(eligibleChatIds);
            if (draft.isEmpty()) {
                needsChat = true;
                return;
            }
            chats.clear();
            chats.addAll(draft);
            if (mode == Mode.DISCONNECTED) {
                mode = Mode.ENABLED;
            }
            begin();
        }

        void togglePause() {
            if (mode != Mode.DISCONNECTED) {
                mode = mode == Mode.PAUSED ? Mode.ENABLED : Mode.PAUSED;
                begin();
            }
        }

        void disconnect() {
            mode = Mode.DISCONNECTED;
            chats.clear();
            begin();
        }
    }
    private final Map<String, IdentityData.Privacy> preferences = new HashMap<>();
    private final Map<String, Fields> edited = new HashMap<>();
    enum WallPresentation { STANDARD, QUOTE }

    static final class WallDraft {
        final String profileId;
        String title = "";
        String text = "";
        WallPresentation presentation = WallPresentation.STANDARD;

        WallDraft(String profileId) {
            this.profileId = profileId;
        }
    }

    static final class WallNote {
        final String title;
        final String text;
        final WallPresentation presentation;

        WallNote(WallDraft draft) {
            title = draft.title.trim();
            text = draft.text.trim();
            presentation = draft.presentation;
        }
    }

    private final Map<String, List<WallNote>> wallNotes = new HashMap<>();
    private WallDraft wallDraft;

    List<WallNote> wallNotes(String profileId) {
        return wallNotes.getOrDefault(profileId, Collections.emptyList());
    }

    WallDraft wallDraft(String profileId) {
        return wallDraft != null && wallDraft.profileId.equals(profileId) ? wallDraft : null;
    }

    WallDraft beginWallNote(String profileId) {
        WallDraft existing = wallDraft(profileId);
        if (existing != null) {
            return existing;
        }
        wallDraft = new WallDraft(profileId);
        return wallDraft;
    }

    void discardWallNote(WallDraft draft) {
        if (wallDraft == draft) {
            wallDraft = null;
        }
    }

    boolean publishWallNote(WallDraft draft) {
        if (wallDraft != draft || draft.text.trim().isEmpty()) {
            return false;
        }
        wallNotes.computeIfAbsent(draft.profileId, ignored -> new ArrayList<>()).add(0, new WallNote(draft));
        wallDraft = null;
        return true;
    }
    private final Map<String, Boolean> likedPosts = new HashMap<>();
    private final Map<String, Career> editedCareers = new HashMap<>();
    private final Map<String, Boolean> availability = new HashMap<>();
    private final Set<String> requestedCareers = new LinkedHashSet<>();
    private final Set<String> cooperationInterests = new LinkedHashSet<>();
    private final Map<String, GiftDisplay> giftDisplays = new HashMap<>();
    private final Map<String, Claim> claimedGifts = new LinkedHashMap<>();

    private static final class GiftDisplay {
        final Set<String> showcaseIds = new LinkedHashSet<>();
        final Set<String> visibleIds = new LinkedHashSet<>();
        GiftBadge name;
        GiftBadge avatar;

        GiftDisplay(IdentityData.Profile profile, List<IdentityData.Gift> gifts) {
            name = new GiftBadge(profile.nameGiftId, profile.presentation.nameGift);
            avatar = new GiftBadge(profile.avatarGiftId, profile.presentation.avatarGift);
            for (IdentityData.Gift gift : gifts) {
                if (gift.visible) {
                    visibleIds.add(gift.id);
                }
                if (gift.onShowcase) {
                    showcaseIds.add(gift.id);
                }
            }
        }
    }

    private static final class GiftBadge {
        final String id;
        final String artwork;

        GiftBadge(String id, String artwork) {
            this.id = id;
            this.artwork = artwork;
        }
    }

    private static final class Claim {
        final String profileId;
        final String productId;

        Claim(String profileId, String productId) {
            this.profileId = profileId;
            this.productId = productId;
        }
    }

    static final class Career {
        final IdentityData.Experience current;
        final List<String> skills;

        Career(IdentityData.Experience current, List<String> skills) {
            this.current = current;
            this.skills = Collections.unmodifiableList(new ArrayList<>(skills));
        }
    }

    IdentityData.Profile profile(IdentityData data, String id) {
        if (removedSubprofiles.contains(id)) {
            return data.profile("personal");
        }
        IdentityData.Profile local = localSubprofiles.get(id);
        return local == null ? data.profile(id) : local;
    }

    List<IdentityData.Profile> ownedProfiles(IdentityData data) {
        List<IdentityData.Profile> result = data.ownedProfiles();
        result.removeIf(profile -> removedSubprofiles.contains(profile.id));
        result.addAll(localSubprofiles.values());
        return result;
    }

    String effectiveContext(String id) {
        return id == null || id.isEmpty() || removedSubprofiles.contains(id) ? "personal" : id;
    }

    void startSubprofileDraft(IdentityData data, IdentityData.Profile existing) {
        if (existing == null) {
            String name = fields(data.profile("personal")).name;
            subprofileDraft = new SubprofileEditor.Draft("", name, "", "", "", SubprofileEditor.DEFAULT_TINT);
        } else if (existing.owned && existing.subprofile && !existing.id.equals(previewId)
                && !removedSubprofiles.contains(existing.id)) {
            Fields values = fields(existing);
            IdentityPresentation appearance = presentation(existing);
            subprofileDraft = new SubprofileEditor.Draft(existing.id, values.name, values.occupation, values.bio,
                    appearance.photo, appearance.tint);
        }
    }

    boolean cancelSubprofileDraft() {
        if (subprofileDraft == null) {
            return false;
        }
        subprofileDraft = null;
        return true;
    }

    void saveSubprofile(IdentityData data) {
        SubprofileEditor.Draft draft = subprofileDraft;
        if (draft == null || draft.name.trim().isEmpty()) {
            throw new IllegalStateException("A named subprofile draft is required");
        }
        String name = draft.name.trim();
        String occupation = draft.occupation.trim();
        String status = draft.status.trim();
        if (draft.creating()) {
            String id = "local-profile-" + (++nextSubprofileId);
            IdentityData.Profile primary = data.profile("personal");
            IdentityPresentation look = new IdentityPresentation(name, draft.photo, "", "", "", draft.tint);
            localSubprofiles.put(id, new IdentityData.Profile(id, look, primary.username, occupation, status));
            closePreview();
            select(id);
        } else {
            IdentityData.Profile existing = profile(data, draft.profileId);
            if (!existing.owned || !existing.subprofile || !existing.id.equals(draft.profileId)
                    || existing.id.equals(previewId)) {
                throw new IllegalStateException("The subprofile cannot be edited");
            }
            Fields previous = fields(existing);
            IdentityPresentation look = presentation(existing);
            subprofileAppearance.put(existing.id, new IdentityPresentation(name, draft.photo,
                    look.nameGift, look.avatarGift, look.emojiStatus, draft.tint));
            edit(existing, new Fields(name, occupation, status, previous.about, previous.city,
                    previous.username, draft.photo, previous.website, previous.interests));
        }
        subprofileDraft = null;
    }

    boolean removeSubprofile(IdentityData.Profile profile) {
        if (!profile.owned || !profile.subprofile || profile.id.equals(previewId)
                || !removedSubprofiles.add(profile.id)) {
            return false;
        }
        localSubprofiles.remove(profile.id);
        subprofileAppearance.remove(profile.id);
        edited.remove(profile.id);
        preferences.remove(profile.id);
        sections.remove(profile.id);
        scroll.keySet().removeIf(key -> key.startsWith(profile.id + ":"));
        if (profile.id.equals(selectedId)) {
            select("personal");
        }
        if (profile.id.equals(pairedPreviewId)) {
            pairedPreviewId = null;
        }
        if (subprofileDraft != null && profile.id.equals(subprofileDraft.profileId)) {
            subprofileDraft = null;
        }
        return true;
    }

    void select(String id) {
        selectedId = id;
        sections.put(id, Section.WALL);
    }

    void preview(String id) {
        select(id);
        previewId = id;
        pairedPreviewId = null;
    }

    void previewRelated(String id) {
        if (pairedPreviewId == null) {
            pairedPreviewId = selectedId;
        }
        select(id);
        previewId = id;
    }

    String viewedId(String destinationId) {
        if ("self".equals(destinationId)) {
            return selectedId;
        }
        if (previewId != null && destinationId.equals(pairedPreviewId)) {
            return previewId;
        }
        return destinationId;
    }

    void closePreview() {
        if (pairedPreviewId != null) {
            select(pairedPreviewId);
        }
        previewId = null;
        pairedPreviewId = null;
    }

    boolean backFromPreview() {
        if (previewId == null) {
            return false;
        }
        closePreview();
        return true;
    }

    IdentityData.Privacy privacy(IdentityData.Profile profile) {
        return preferences.getOrDefault(profile.id, profile.privacy);
    }

    void setPrivacy(IdentityData.Profile profile, IdentityData.Privacy privacy) {
        preferences.put(profile.id, privacy);
    }

    Fields fields(IdentityData.Profile profile) {
        Fields changes = edited.get(profile.id);
        return changes != null ? changes
                : new Fields(profile.presentation.name, profile.occupation, profile.bio, profile.about, profile.city,
                        profile.username, profile.presentation.photo, profile.websiteLabel, profile.interests);
    }

    boolean cancelMainProfileDraft() {
        if (mainProfileDraft == null) {
            return false;
        }
        mainProfileDraft = null;
        return true;
    }

    void edit(IdentityData.Profile profile, Fields fields) {
        edited.put(profile.id, fields);
    }

    IdentityPresentation presentation(IdentityData.Profile profile) {
        Fields changes = edited.get(profile.id);
        IdentityPresentation person = subprofileAppearance.getOrDefault(profile.id, profile.presentation);
        if (changes != null) {
            person = profile.subprofile ? person.withName(changes.name)
                    : new IdentityPresentation(changes.name, changes.photo, person.nameGift, person.avatarGift,
                            person.emojiStatus, person.tint);
        }
        if (!privacy(profile).gifts) {
            return person.withGifts("", "");
        }
        GiftDisplay display = giftDisplays.get(profile.id);
        return display == null ? person : person.withGifts(display.name.artwork, display.avatar.artwork);
    }

    boolean canManageGifts(IdentityData.Profile profile) {
        return profile.owned && !profile.subprofile && !profile.id.equals(previewId);
    }

    String giftId(IdentityData.Profile profile, Placement placement) {
        if (placement == Placement.SHOWCASE) {
            throw new IllegalArgumentException("The showcase can contain several gifts");
        }
        GiftDisplay display = giftDisplays.get(profile.id);
        if (display == null) {
            return placement == Placement.AVATAR ? profile.avatarGiftId : profile.nameGiftId;
        }
        return (placement == Placement.AVATAR ? display.avatar : display.name).id;
    }

    boolean canSeeGift(IdentityData.Profile profile, IdentityData.Gift gift, boolean includeBadge) {
        GiftDisplay display = giftDisplays.get(profile.id);
        boolean visible = display == null ? gift.visible : display.visibleIds.contains(gift.id);
        return canManageGifts(profile) || visible
                || includeBadge && (gift.id.equals(giftId(profile, Placement.AVATAR))
                    || gift.id.equals(giftId(profile, Placement.NAME)));
    }

    void setGiftPlacement(IdentityData.Profile profile, List<IdentityData.Gift> owned,
                          IdentityData.Gift gift, Placement placement, boolean enabled) {
        if (!canManageGifts(profile) || !profile.id.equals(gift.profileId) || !owned.contains(gift)) {
            throw new IllegalArgumentException("Gift is outside the manageable collection");
        }
        GiftDisplay display = giftDisplays.computeIfAbsent(profile.id, id -> new GiftDisplay(profile, owned));
        switch (placement) {
            case SHOWCASE:
                if (enabled) {
                    display.showcaseIds.add(gift.id);
                    display.visibleIds.add(gift.id);
                } else {
                    display.showcaseIds.remove(gift.id);
                    display.visibleIds.remove(gift.id);
                }
                break;
            case AVATAR:
                display.avatar = editBadge(display.avatar, gift, enabled);
                break;
            case NAME:
                display.name = editBadge(display.name, gift, enabled);
                break;
        }
    }

    private static GiftBadge editBadge(GiftBadge current, IdentityData.Gift gift, boolean enabled) {
        if (enabled) {
            return new GiftBadge(gift.id, gift.artwork);
        }
        return current.id.equals(gift.id) ? new GiftBadge("", "") : current;
    }

    List<IdentityData.Gift> gifts(IdentityData data, IdentityData.Profile profile) {
        List<IdentityData.Gift> gifts = data.gifts(profile);
        for (Map.Entry<String, Claim> entry : claimedGifts.entrySet()) {
            Claim claim = entry.getValue();
            if (claim.profileId.equals(profile.id)) {
                gifts.add(data.productGift(entry.getKey(), profile.id, claim.productId, false, false));
            }
        }
        return gifts;
    }

    boolean claimGift(String profileId, String giftId, String productId) {
        return "personal".equals(profileId)
                && claimedGifts.putIfAbsent(giftId, new Claim(profileId, productId)) == null;
    }

    boolean onShowcase(IdentityData.Gift gift) {
        GiftDisplay display = giftDisplays.get(gift.profileId);
        return display == null ? gift.onShowcase : display.showcaseIds.contains(gift.id);
    }

    Career career(IdentityData.Profile profile) {
        Career edited = editedCareers.get(profile.id);
        if (edited != null) {
            return edited;
        }
        IdentityData.Experience current = profile.experience.isEmpty() ? null : profile.experience.get(0);
        return new Career(current, profile.skills);
    }

    void editCareer(IdentityData.Profile profile, IdentityData.Experience current, List<String> skills) {
        if (canEditCareer(profile)) {
            editedCareers.put(profile.id, new Career(current, skills));
        }
    }

    boolean openToWork(IdentityData.Profile profile) {
        return availability.getOrDefault(profile.id, profile.openToWork);
    }

    void setOpenToWork(IdentityData.Profile profile, boolean open) {
        if (canEditCareer(profile)) {
            availability.put(profile.id, open);
        }
    }

    boolean careerRequested(IdentityData.Profile profile) {
        return requestedCareers.contains(profile.id);
    }

    void requestCareer(IdentityData.Profile profile) {
        if (!canEditCareer(profile) && !profile.subprofile && !privacy(profile).career) {
            requestedCareers.add(profile.id);
        }
    }

    boolean cooperationMarked(IdentityData.Profile profile) {
        return cooperationInterests.contains(profile.id);
    }

    void markCooperation(IdentityData.Profile profile) {
        if (!canEditCareer(profile) && !profile.subprofile && privacy(profile).career) {
            cooperationInterests.add(profile.id);
        }
    }

    private boolean canEditCareer(IdentityData.Profile profile) {
        return profile.owned && !profile.subprofile && !profile.id.equals(previewId);
    }

    boolean liked(IdentityData.Post post) {
        return likedPosts.getOrDefault(post.id, post.liked);
    }

    void toggleLike(IdentityData.Post post) {
        likedPosts.put(post.id, !liked(post));
    }
}
