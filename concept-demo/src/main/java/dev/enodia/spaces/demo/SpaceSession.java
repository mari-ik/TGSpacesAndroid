package dev.enodia.spaces.demo;

import android.graphics.Bitmap;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Offline choices live only for the current demo session. */
final class SpaceSession {
    enum Tab { OVERVIEW, CONVERSATIONS, FEED, MATERIALS, INFO, PEOPLE }
    enum DirectoryFilter { ALL, OWNED, MEMBER }
    enum DirectorySort { NAME, NAME_DESC, ACTIVITY }
    enum Mode {
        ALL("all"), SELECTED("selected"), WRITTEN("written"), NONE("none");

        private final String key;

        Mode(String key) {
            this.key = key;
        }

        static Mode fromKey(String key) {
            for (Mode mode : values()) {
                if (mode.key.equals(key)) {
                    return mode;
                }
            }
            throw new IllegalArgumentException("Unknown chat visibility mode: " + key);
        }
    }

    static final class Choice {
        Mode mode;
        final Set<String> selected;

        Choice(Mode mode, Iterable<String> selected) {
            this.mode = mode;
            this.selected = new LinkedHashSet<>();
            for (String id : selected) {
                this.selected.add(id);
            }
        }
    }

    static final class Detail {
        Tab tab = Tab.OVERVIEW;
        Tab participantsReturnTab = Tab.OVERVIEW;
        String participantsQuery = "";
        int participantsRole;
        boolean participantsOpenedFromHeader;
        String roomQuery = "";
        String materialKind = "all";
        String roomSection = "all";
        boolean onlyUnread;
        boolean groupedRooms = true;
        boolean left;
        boolean requested;
        boolean rejoined;
        String editedName;
        String editedDescription;
        String editedAbout;
        Boolean editedAccess;
        SpaceEditSheet.Palette palette;
        Boolean editedPattern;
        Bitmap logoImage;
        Bitmap cardImage;
        Choice visibility;
        Choice visibilityDraft;
        String visibilityQuery = "";
        int visibilityScroll;
        final Map<Tab, Integer> scroll = new EnumMap<>(Tab.class);
        final Map<String, Boolean> expanded = new HashMap<>();
        final Map<String, Boolean> checklist = new HashMap<>();
        final Map<String, Boolean> hiddenBlocks = new HashMap<>();
        final Set<String> locallyWritten = new LinkedHashSet<>();
    }

    String directoryQuery = "";
    DirectoryFilter directoryFilter = DirectoryFilter.ALL;
    DirectorySort directorySort = DirectorySort.NAME;
    int directoryScroll;
    final Set<String> pinned = new LinkedHashSet<>();
    private final Map<String, Detail> details = new HashMap<>();

    Detail detail(SpaceData.Space space) {
        Detail found = details.get(space.id);
        if (found != null) {
            return found;
        }
        Detail created = new Detail();
        created.visibility = new Choice(space.initialMode, space.initiallyFollowed);
        details.put(space.id, created);
        return created;
    }

    void editSpace(SpaceData.Space space, String name, String description, String about, boolean isPublic) {
        Detail presentation = detail(space);
        presentation.editedName = name;
        presentation.editedDescription = description;
        presentation.editedAbout = about;
        presentation.editedAccess = isPublic;
        applyEdits(space, presentation);
    }

    void editTheme(SpaceData.Space space, SpaceEditSheet.Palette palette, boolean pattern) {
        Detail presentation = detail(space);
        presentation.palette = palette;
        presentation.editedPattern = pattern;
        applyEdits(space, presentation);
    }

    void editArtwork(SpaceData.Space space, Bitmap logo, Bitmap card) {
        Detail presentation = detail(space);
        presentation.logoImage = logo;
        presentation.cardImage = card;
        applyEdits(space, presentation);
    }

    void restoreEdits(SpaceData data) {
        for (SpaceData.Space space : data.all()) {
            Detail presentation = details.get(space.id);
            if (presentation != null) {
                applyEdits(space, presentation);
            }
        }
    }

    private void applyEdits(SpaceData.Space space, Detail presentation) {
        if (presentation.editedName != null) {
            space.name = presentation.editedName;
            space.description = presentation.editedDescription;
            space.about = presentation.editedAbout;
            space.isPublic = presentation.editedAccess;
        }
        if (presentation.palette != null) {
            SpaceEditSheet.Palette palette = presentation.palette;
            space.accent = palette.accent;
            space.strongAccent = palette.strong;
            space.gradientStart = palette.start;
            space.gradientEnd = palette.end;
            space.chatPalette = palette.name().toLowerCase(Locale.ROOT);
        }
        if (presentation.editedPattern != null) {
            space.headerPattern = presentation.editedPattern;
        }
        space.logoImage = presentation.logoImage;
        space.cardImage = presentation.cardImage;
    }

    boolean isMember(SpaceData.Space space) {
        Detail state = detail(space);
        return !state.left && (state.rejoined || space.owns() || "member".equals(space.membership)
                || "admin".equals(space.membership));
    }

    boolean canManage(SpaceData.Space space) {
        return isMember(space) && (space.owns() || "admin".equals(space.membership));
    }

    void leave(SpaceData.Space space) {
        if (!space.owns()) {
            Detail state = detail(space);
            state.left = true;
            state.rejoined = false;
            state.requested = false;
            state.visibility = new Choice(Mode.NONE, Collections.emptyList());
            state.visibilityDraft = null;
        }
    }

    void joinOrRequest(SpaceData.Space space) {
        Detail state = detail(space);
        if (space.isPublic) {
            state.left = false;
            state.rejoined = true;
        } else {
            state.requested = true;
        }
    }

    boolean canRead(SpaceData.Space space, SpaceData.Room room) {
        return isMember(space) ? room.memberReadable : room.publicReadable;
    }

    boolean isFollowed(SpaceData.Space space, SpaceData.Room room) {
        if (!isMember(space) || !canRead(space, room)) {
            return false;
        }
        Choice choice = detail(space).visibility;
        return choice.mode == Mode.ALL
                || choice.mode == Mode.SELECTED && choice.selected.contains(room.id)
                || choice.mode == Mode.WRITTEN && (room.written || detail(space).locallyWritten.contains(room.id));
    }

    void recordLocalMessage(SpaceData.Space space, String roomId) {
        for (SpaceData.Room room : space.rooms) {
            if (room.id.equals(roomId) && "group".equals(room.kind) && isMember(space) && canRead(space, room)) {
                detail(space).locallyWritten.add(roomId);
                return;
            }
        }
    }

    List<SpaceData.Room> followedRooms(SpaceData.Space space) {
        List<SpaceData.Room> result = new ArrayList<>();
        for (SpaceData.Room room : space.rooms) {
            if (isFollowed(space, room)) {
                result.add(room);
            }
        }
        return result;
    }

    void toggleRoomFollowing(SpaceData.Space space, String roomId) {
        if (!isMember(space)) {
            return;
        }
        for (SpaceData.Room room : space.rooms) {
            if (room.id.equals(roomId) && !"direct".equals(room.kind) && canRead(space, room)) {
                Set<String> selected = new LinkedHashSet<>();
                for (SpaceData.Room followed : followedRooms(space)) {
                    selected.add(followed.id);
                }
                if (!selected.remove(roomId)) {
                    selected.add(roomId);
                }
                detail(space).visibility = new Choice(selected.isEmpty() ? Mode.NONE : Mode.SELECTED, selected);
                return;
            }
        }
    }

    void editVisibility(SpaceData.Space space) {
        if (!isMember(space)) {
            return;
        }
        Detail state = detail(space);
        Set<String> current = new LinkedHashSet<>();
        for (SpaceData.Room room : followedRooms(space)) {
            current.add(room.id);
        }
        state.visibilityDraft = new Choice(state.visibility.mode, current);
        state.visibilityQuery = "";
        state.visibilityScroll = 0;
    }

    void saveVisibility(SpaceData.Space space) {
        Detail state = detail(space);
        Choice draft = state.visibilityDraft;
        if (draft == null || !isMember(space)) {
            return;
        }
        Set<String> allowed = new LinkedHashSet<>();
        for (SpaceData.Room room : space.rooms) {
            if (canRead(space, room) && draft.selected.contains(room.id)) {
                allowed.add(room.id);
            }
        }
        if (draft.mode == Mode.SELECTED && allowed.isEmpty()) {
            state.visibility = new Choice(Mode.NONE, allowed);
        } else {
            state.visibility = new Choice(draft.mode, allowed);
        }
        state.visibilityDraft = null;
    }

    boolean closeVisibility(SpaceData.Space space) {
        Detail state = detail(space);
        if (state.visibilityDraft == null) {
            return false;
        }
        state.visibilityDraft = null;
        return true;
    }
}
