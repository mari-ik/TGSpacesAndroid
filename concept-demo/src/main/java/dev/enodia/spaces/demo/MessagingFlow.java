package dev.enodia.spaces.demo;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import dev.enodia.spaces.ui.home.HomeViews;
import dev.enodia.spaces.ui.identity.IdentityMark;
import dev.enodia.spaces.ui.identity.IdentityPresentation;
import dev.enodia.spaces.ui.menu.ConceptPopup;
import dev.enodia.spaces.ui.messaging.ChatAppearance;
import dev.enodia.spaces.ui.messaging.MessagingViews;

final class MessagingFlow {
    interface Host {
        void back();
        String contextId();
        void selectContext(String profileId);
        void openConversation(String id);
        void openMessage(String conversationId, String messageId);
        void openProfile(String id);
        void openSpaces();

        default void openDirectoryMenu() {}

        default void openDirectoryMenu(View anchor) {
            openDirectoryMenu();
        }

        default void switchCommunicationTab(boolean spaces) {
            if (spaces) {
                openSpaces();
            }
        }

        default void openChatStory(String id, boolean space) {}

        default boolean canViewSpaceStory(String id) { return false; }

        default IdentityPresentation spaceIdentity(String id) { return null; }
        void saveMessage(View anchor, String conversationId, String sourceLabel, MessagingViews.Message message);

        default boolean openPost(String id) {
            return false;
        }

        default boolean canAccessRoom(String spaceId, String roomId, boolean memberOnly) {
            return false;
        }

        default ChatAppearance.Palette chatPalette(String spaceId) {
            return ChatAppearance.Palette.SAND;
        }

        default void sentLocalMessage(String spaceId, String roomId) {}

        default void redraw() {
            selectContext(contextId());
        }

        default boolean spaceConversationVisible(String spaceId, String conversationId, boolean initiallyVisible) {
            return initiallyVisible;
        }

        default void toggleSpaceConversationFollowing(String spaceId, String conversationId) {}

        default void openSpaceConversation(String spaceId, String conversationId) {
            openConversation(conversationId);
        }

        default void openConversationSpace(String spaceId) {
            openSpaces();
        }
    }

    private final Context context;
    private final MessagingData data;
    private final MessagingSession session;
    private final IdentityData identities;
    private final ProfileSession profiles;
    private final Host host;
    private final MessagingViews views;
    private final Locale locale;

    MessagingFlow(Context context, MessagingData data, MessagingSession session, IdentityData identities,
                  ProfileSession profiles, Host host) {
        this.context = context;
        this.data = data;
        this.session = session;
        this.identities = identities;
        this.profiles = profiles;
        this.host = host;
        locale = context.getResources().getConfiguration().getLocales().get(0);
        views = new MessagingViews(context, HomeViews.Theme.dark(),
                key -> IdentityData.drawable(context, key), this::label);
    }

    View chats() {
        String contextId = currentContext();
        IdentityPresentation active = profiles.presentation(profiles.profile(identities, contextId));
        MessagingViews.StoryStrip avatars = new ChatStoriesFlow(context).collapsingAvatarStrip(active,
                anchor -> chooseContext(false, anchor), storyDeck(false),
                item -> host.openProfile(item.story.publisher));
        return views.collapsingChatsDirectory(label("chat_search"), session.chatQuery,
                value -> session.chatQuery = value, chatControls(), this::chatRows, label("empty_chats"),
                session.offset("chats", 0), offset -> session.rememberOffset("chats", offset),
                avatars, host::openDirectoryMenu);
    }

    View communicationAppBar(boolean spaces) {
        return views.communicationAppBar(communicationTabs(spaces), host::openDirectoryMenu);
    }

    private List<MessagingViews.Control> communicationTabs(boolean spaces) {
        return Arrays.asList(
                new MessagingViews.Control(label("chats_title"), !spaces,
                        spaces ? () -> host.switchCommunicationTab(false) : null),
                new MessagingViews.Control(label("spaces_title"), spaces,
                        spaces ? null : () -> host.switchCommunicationTab(true)));
    }

    View contacts() {
        IdentityData.Profile scope = profiles.profile(identities, session.contactsProfile.isEmpty()
                ? MessagingData.PERSONAL : session.contactsProfile);
        if (!session.contactsProfile.isEmpty() && (!scope.owned || !scope.id.equals(session.contactsProfile))) {
            session.contactsProfile = "";
        }
        boolean scoped = !session.contactsProfile.isEmpty();
        String scopeName = !scoped ? label("all_contacts") : MessagingData.PERSONAL.equals(scope.id)
                ? context.getString(R.string.identity_privacy_main_profile) : profiles.presentation(scope).name;
        String tagName = contactTags().getOrDefault(session.contactsTag, label("all_tags"));
        List<MessagingViews.Control> filters = new ArrayList<>();
        filters.add(MessagingViews.Control.option(label("contacts_scope"), scoped, R.drawable.space_ui_user,
                scopeName, anchor -> chooseContext(true, anchor))
                .clearable(scopeName, () -> {session.contactsProfile = ""; redraw();}));
        filters.add(MessagingViews.Control.option(label("online"), session.contactsOnline, R.drawable.space_ui_users,
                null, anchor -> {session.contactsOnline = !session.contactsOnline; redraw();})
                .clearable(label("online"), () -> {session.contactsOnline = false; redraw();}));
        filters.add(MessagingViews.Control.option(tagName, !session.contactsTag.isEmpty(),
                R.drawable.identity_ic_bookmark, null, this::chooseTag)
                .clearable(tagName, () -> {session.contactsTag = ""; redraw();}));
        if (scoped || session.contactsOnline || !session.contactsTag.isEmpty()) {
            filters.add(MessagingViews.Control.option(context.getString(R.string.contact_filter_reset), false,
                    dev.enodia.spaces.ui.R.drawable.concept_popup_close, null, anchor -> {
                        session.contactsProfile = "";
                        session.contactsOnline = false;
                        session.contactsTag = "";
                        redraw();
                    }));
        }
        MessagingViews.Control grouping = MessagingViews.Control.option(label("group_" + key(session.grouping)),
                session.grouping != MessagingSession.Grouping.NONE, R.drawable.space_ui_layers, null,
                this::chooseGrouping);
        return views.contactsDirectory(label("contacts_title"), label("contact_search"), session.contactQuery,
                value -> session.contactQuery = value, filters, grouping, this::contactRows, label("empty_contacts"),
                session.offset("contacts", 0), offset -> session.rememberOffset("contacts", offset),
                host::openDirectoryMenu);
    }

    View spaceAvatarStrip() {
        String id = currentContext();
        IdentityPresentation active = profiles.presentation(profiles.profile(identities, id));
        return new ChatStoriesFlow(context).avatarStrip(active, anchor -> chooseContext(false, anchor),
                storyDeck(true), item -> host.openConversationSpace(item.story.publisher));
    }

    Dialog storyViewer(String id, boolean spaces) {
        List<ChatStoriesFlow.Item> stories = storyDeck(spaces);
        for (int index = 0; index < stories.size(); index++) {
            if (stories.get(index).story.id.equals(id)) {
                return new ChatStoriesFlow(context).viewer(stories, index, item -> session.viewStory(item.story));
            }
        }
        return null;
    }

    private List<ChatStoriesFlow.Item> storyDeck(boolean spaces) {
        String role = currentContext();
        List<ChatStoriesFlow.Item> result = new ArrayList<>();
        for (MessagingData.Story story : data.stories()) {
            if (story.space != spaces || (!MessagingData.PERSONAL.equals(role) && !role.equals(story.contextId))) {
                continue;
            }
            if (story.space && !host.canViewSpaceStory(story.publisher)) {
                continue;
            }
            IdentityPresentation person = story.space ? host.spaceIdentity(story.publisher)
                    : profiles.presentation(identities.profile(story.publisher));
            if (person != null) {
                result.add(new ChatStoriesFlow.Item(story, person));
            }
        }
        return result;
    }

    boolean canOpenConversation(String id) {
        MessagingData.Thread thread = thread(id);
        return thread != null && (thread.spaceId.isEmpty() || host.canAccessRoom(thread.spaceId, id, false));
    }

    private boolean canWrite(MessagingData.Thread thread) {
        return thread.canWrite && (thread.spaceId.isEmpty()
                || host.canAccessRoom(thread.spaceId, thread.id, true));
    }

    /** Resolve existing conversations and create a local one for an approved contact as needed. */
    boolean openContactConversation(String id) {
        if (thread(id) == null) {
            for (IdentityData.Profile person : identities.contacts("")) {
                if (person.id.equals(id)) {
                    String scope = person.contextIds.contains(currentContext()) ? currentContext()
                            : person.contextIds.isEmpty() ? MessagingData.PERSONAL : person.contextIds.get(0);
                    session.startConversation(id, scope);
                    break;
                }
            }
        }
        if (thread(id) == null) {
            return false;
        }
        host.openConversation(id);
        return true;
    }

    View conversation(String id, String focusMessageId) {
        MessagingData.Thread thread = thread(id);
        if (thread == null) {
            throw new IllegalArgumentException("Unknown demo conversation " + id);
        }
        session.markRead(thread);
        IdentityPresentation mark = mark(thread);
        String subtitle = thread.kind == MessagingData.Kind.DIRECT ? identities.profile(id).status : thread.spaceName;
        Runnable personAction = thread.kind == MessagingData.Kind.DIRECT
                ? () -> host.openProfile(id) : () -> host.openConversationSpace(thread.spaceId);
        Consumer<View> roomMenu = thread.kind == MessagingData.Kind.DIRECT
                ? anchor -> showConversationMenu(anchor, thread) : anchor -> showRoomPreferences(anchor, thread);
        return views.conversation(mark, subtitle, session.history(thread), focusMessageId,
                thread.kind == MessagingData.Kind.CHANNEL, thread.kind == MessagingData.Kind.GROUP,
                canWrite(thread), thread.kind == MessagingData.Kind.DIRECT, host.chatPalette(thread.spaceId),
                session.draft(id), session.offset("conversation:" + id, -1),
                offset -> session.rememberOffset("conversation:" + id, offset), host::back, personAction,
                roomMenu, new MessagingViews.ConversationActions() {
                    @Override public void draftChanged(String draft) {
                        session.updateDraft(id, draft);
                    }

                    @Override public MessagingViews.Message append(String text) {
                        if (!canWrite(thread)) {
                            return null;
                        }
                        long timestamp = System.currentTimeMillis();
                        String time = DateFormat.getTimeFormat(context).format(new Date(timestamp));
                        MessagingViews.Message sent = session.append(thread, text, time, timestamp);
                        if (!thread.spaceId.isEmpty()) {
                            host.sentLocalMessage(thread.spaceId, thread.id);
                        }
                        return sent;
                    }

                    @Override public void save(View anchor, MessagingViews.Message message) {
                        host.saveMessage(anchor, id, mark.name, message);
                    }

                    @Override public void openPublication(String postId) {
                        host.openPost(postId);
                    }
                });
    }

    void forwardPublication(FeedData.Post post) {
        List<MessagingData.Thread> candidates = new ArrayList<>(data.threads());
        for (String id : session.newContacts().keySet()) {
            if (data.thread(id) == null) {
                MessagingData.Thread contact = thread(id);
                if (contact != null) {
                    candidates.add(contact);
                }
            }
        }
        List<MessagingData.Thread> destinations = new ArrayList<>();
        List<String> names = new ArrayList<>();
        String role = currentContext();
        for (MessagingData.Thread candidate : candidates) {
            if (!canWrite(candidate) || candidate.kind == MessagingData.Kind.CHANNEL
                    || !MessagingData.PERSONAL.equals(role) && !candidate.contextId.equals(role)
                    || !candidate.spaceId.isEmpty() && !host.spaceConversationVisible(
                            candidate.spaceId, candidate.id, candidate.initiallyVisible)) {
                continue;
            }
            destinations.add(candidate);
            names.add(mark(candidate).name + (candidate.spaceName.isEmpty() ? "" : " · " + candidate.spaceName));
        }
        android.app.AlertDialog.Builder picker = new android.app.AlertDialog.Builder(context)
                .setTitle(R.string.reading_forward_picker).setNegativeButton(android.R.string.cancel, null);
        if (destinations.isEmpty()) {
            picker.setMessage(R.string.reading_no_forward_chats);
        } else {
            picker.setItems(names.toArray(new String[0]), (dialog, index) -> {
                MessagingData.Thread target = destinations.get(index);
                if (!canWrite(target)) {
                    return;
                }
                long timestamp = System.currentTimeMillis();
                String formattedTime = DateFormat.getTimeFormat(context).format(new Date(timestamp));
                session.forward(target, post, formattedTime, timestamp);
                if (!target.spaceId.isEmpty()) {
                    host.sentLocalMessage(target.spaceId, target.id);
                }
                android.widget.Toast.makeText(context, context.getString(R.string.reading_forwarded_notice,
                        mark(target).name), android.widget.Toast.LENGTH_SHORT).show();
                host.redraw();
            });
        }
        picker.show();
    }

    private List<List<MessagingViews.Control>> chatControls() {
        List<MessagingViews.Control> sections = communicationTabs(false);
        List<MessagingViews.Control> folders = new ArrayList<>();
        for (MessagingSession.Folder folder : MessagingSession.Folder.values()) {
            folders.add(new MessagingViews.Control(label("folder_" + key(folder)), session.folder == folder,
                    () -> {session.folder = folder; redraw();}, folder == MessagingSession.Folder.UNREAD ? unreadChatCount() : 0));
        }
        List<MessagingViews.Control> filters = Arrays.asList(
                MessagingViews.Control.option(label("main_only"), session.mainOnly, R.drawable.space_ui_home,
                        null, anchor -> {session.mainOnly = !session.mainOnly; redraw();}),
                MessagingViews.Control.option(label("awaiting_reply"), session.awaitingReply, R.drawable.space_ui_chat,
                        null, anchor -> {session.awaitingReply = !session.awaitingReply; redraw();}),
                MessagingViews.Control.option(label("space_filter"), !session.spaces.isEmpty(),
                        R.drawable.space_ui_layers, null, this::chooseSpaces));
        return Arrays.asList(sections, folders, filters);
    }

    private List<MessagingViews.Entry> chatRows() {
        List<MessagingData.Thread> threads = new ArrayList<>(data.threads());
        for (String contactId : session.newContacts().keySet()) {
            if (data.thread(contactId) == null) {
                threads.add(thread(contactId));
            }
        }
        threads.sort(Comparator.comparing((MessagingData.Thread value) -> value.pinned).reversed()
                .thenComparing(Comparator.comparingLong(session::lastActivity).reversed()));
        List<MessagingViews.Entry> rows = new ArrayList<>();
        String query = session.chatQuery.trim().toLowerCase(locale);
        for (MessagingData.Thread thread : threads) {
            if (!visible(thread)) {
                continue;
            }
            IdentityPresentation mark = mark(thread);
            MessagingViews.Message last = session.latestMessage(thread);
            String preview = preview(last, label("no_messages"));
            if (!(mark.name + " " + thread.spaceName + " " + preview).toLowerCase(locale).contains(query)) {
                continue;
            }
            int unread = session.unread(thread);
            Runnable open = thread.spaceId.isEmpty() ? () -> host.openConversation(thread.id)
                    : () -> host.openSpaceConversation(thread.spaceId, thread.id);
            rows.add(new MessagingViews.Entry(mark, "", preview, thread.spaceName, last == null ? "" : last.time,
                    format("unread", unread), unread, session.isMuted(thread),
                    thread.kind == MessagingData.Kind.DIRECT && data.contact(thread.id).online, open, null,
                    thread.kind == MessagingData.Kind.GROUP, last != null && last.own, thread.contextTint));
        }
        return rows;
    }

    private int unreadChatCount() {
        int count = 0;
        for (MessagingData.Thread thread : data.threads()) {
            if (inChatList(thread) && session.unread(thread) > 0) {
                count++;
            }
        }
        return count;
    }

    private boolean inChatList(MessagingData.Thread thread) {
        String role = currentContext();
        return (role.equals(MessagingData.PERSONAL) || thread.contextId.equals(role))
                && (!session.mainOnly || thread.contextId.equals(MessagingData.PERSONAL))
                && (session.spaces.isEmpty() || session.spaces.contains(thread.spaceId))
                && (thread.spaceId.isEmpty() || host.spaceConversationVisible(thread.spaceId, thread.id, thread.initiallyVisible))
                && (!session.awaitingReply || session.awaitsReply(thread));
    }

    private boolean visible(MessagingData.Thread thread) {
        if (!inChatList(thread)) {
            return false;
        }
        switch (session.folder) {
            case UNREAD: return session.unread(thread) > 0;
            case DIRECT: return thread.kind == MessagingData.Kind.DIRECT;
            case GROUP: return thread.kind == MessagingData.Kind.GROUP;
            case CHANNEL: return thread.kind == MessagingData.Kind.CHANNEL;
            default: return true;
        }
    }

    private List<MessagingViews.Entry> contactRows() {
        List<IdentityData.Profile> contacts = savedContacts(session.contactsProfile);
        Collator sorting = Collator.getInstance(locale);
        contacts.sort(Comparator.comparing(this::groupKey, sorting)
                .thenComparing(value -> profiles.presentation(value).name, sorting));
        String query = session.contactQuery.trim().toLowerCase(locale);
        List<MessagingViews.Entry> rows = new ArrayList<>();
        String previousGroup = "";
        for (IdentityData.Profile person : contacts) {
            MessagingData.Contact detail = data.contact(person.id);
            IdentityPresentation mark = profiles.presentation(person);
            if ((session.contactsOnline && !detail.online)
                    || (!session.contactsTag.isEmpty() && !detail.hasTag(session.contactsTag))
                    || !(mark.name + " " + person.username + " " + person.occupation)
                        .toLowerCase(locale).contains(query)) {
                continue;
            }
            String group = groupKey(person);
            MessagingData.Thread thread = thread(person.id);
            MessagingViews.Message last = thread == null ? null : session.latestMessage(thread);
            rows.add(MessagingViews.Entry.contact(mark, group.equals(previousGroup) ? "" : group,
                    preview(last, person.occupation), detail.online ? label("online") : person.status, detail.online,
                    () -> host.openProfile(person.id), anchor -> contactMenu(anchor, person.id)));
            previousGroup = group;
        }
        return rows;
    }

    private List<IdentityData.Profile> savedContacts(String contextId) {
        List<IdentityData.Profile> contacts = identities.contacts(contextId);
        session.addedContacts.forEach((id, role) -> {
            if (contextId.isEmpty() || contextId.equals(role)) {
                contacts.add(identities.profile(id));
            }
        });
        return contacts;
    }

    private String groupKey(IdentityData.Profile person) {
        switch (session.grouping) {
            case TAG:
                List<MessagingData.Tag> tags = data.contact(person.id).tags;
                return tags.isEmpty() ? label("no_tag") : tags.get(0).label;
            case LETTER:
                String name = profiles.presentation(person).name;
                return name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(locale);
            default:
                return "";
        }
    }

    private void chooseContext(boolean contacts, View anchor) {
        List<IdentityData.Profile> people = profiles.ownedProfiles(identities);
        String[] titles = new String[people.size()];
        String[] details = new String[titles.length];
        String active = contacts ? session.contactsProfile : currentContext();
        int selected = -1;
        for (int index = 0; index < people.size(); index++) {
            IdentityData.Profile person = people.get(index);
            titles[index] = profiles.presentation(person).name;
            details[index] = profiles.fields(person).occupation;
            if (person.id.equals(active)) {
                selected = index;
            }
        }
        ConceptPopup.chooseWithArtwork(context, anchor, label(contacts ? "contacts_scope" : "choose_profile"),
                titles, details, index -> contextPortrait(people.get(index)),
                selected, people.size() > 1 ? 0 : -1, choice -> {
                    String profile = people.get(choice).id;
                    if (contacts) {
                        session.contactsProfile = profile.equals(active) ? "" : profile;
                        redraw();
                    } else {
                        host.selectContext(profile);
                    }
                });
    }

    private View contextPortrait(IdentityData.Profile profile) {
        IdentityPresentation portrait = profiles.presentation(profile);
        IdentityPresentation bare = portrait.withGifts(portrait.nameGift, "");
        if (!profile.subprofile) {
            return IdentityMark.avatar(context, bare, key -> IdentityData.drawable(context, key), 30);
        }
        FrameLayout ring = new FrameLayout(context);
        int tint = portrait.tint;
        int darker = Color.rgb(Math.round(Color.red(tint) * .65f), Math.round(Color.green(tint) * .65f),
                Math.round(Color.blue(tint) * .65f));
        GradientDrawable edge = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{tint, darker});
        edge.setShape(GradientDrawable.OVAL);
        ring.setBackground(edge);
        int size = Math.round(26 * context.getResources().getDisplayMetrics().density);
        ring.addView(IdentityMark.avatar(context, bare, key -> IdentityData.drawable(context, key), 26),
                new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        return ring;
    }

    private void chooseSpaces(View anchor) {
        Map<String, String> spaces = new LinkedHashMap<>();
        for (MessagingData.Thread thread : data.threads()) {
            if (!thread.spaceId.isEmpty() && (currentContext().equals(MessagingData.PERSONAL)
                    || currentContext().equals(thread.contextId))) {
                spaces.putIfAbsent(thread.spaceId, thread.spaceName);
            }
        }
        List<String> ids = new ArrayList<>(spaces.keySet());
        boolean[] checked = new boolean[ids.size()];
        int[] icons = new int[ids.size()];
        for (int index = 0; index < ids.size(); index++) {
            checked[index] = session.spaces.contains(ids.get(index));
            icons[index] = R.drawable.space_ui_layers;
        }
        ConceptPopup.checklist(context, anchor, label("space_filter"), spaces.values().toArray(new String[0]),
                icons, checked, label("clear"), label("apply"), chosen -> {
                    session.spaces.clear();
                    for (int index = 0; index < chosen.length; index++) {
                        if (chosen[index]) {
                            session.spaces.add(ids.get(index));
                        }
                    }
                    redraw();
                });
    }

    private Map<String, String> contactTags() {
        Map<String, String> choices = new LinkedHashMap<>();
        for (IdentityData.Profile contact : savedContacts("")) {
            for (MessagingData.Tag tag : data.contact(contact.id).tags) {
                choices.putIfAbsent(tag.id, tag.label);
            }
        }
        return choices;
    }

    private void chooseTag(View anchor) {
        Map<String, String> choices = contactTags();
        List<String> ids = new ArrayList<>(choices.keySet());
        ids.sort(Comparator.comparing(choices::get, Collator.getInstance(locale)));
        ids.add(0, "");
        String[] names = new String[ids.size()];
        int[] icons = new int[ids.size()];
        names[0] = label("all_tags");
        Arrays.fill(icons, R.drawable.identity_ic_bookmark);
        for (int index = 1; index < ids.size(); index++) {
            names[index] = choices.get(ids.get(index));
        }
        ConceptPopup.choose(context, anchor, label("tags"), names, icons, null,
                ids.indexOf(session.contactsTag), choice -> {
                    session.contactsTag = ids.get(choice);
                    redraw();
                });
    }

    private void chooseGrouping(View anchor) {
        MessagingSession.Grouping[] options = MessagingSession.Grouping.values();
        String[] labels = new String[options.length];
        int[] icons = new int[options.length];
        Arrays.fill(icons, R.drawable.space_ui_list);
        for (int index = 0; index < options.length; index++) {
            labels[index] = label("group_" + key(options[index]));
        }
        ConceptPopup.choose(context, anchor, label("grouping"), labels, icons, null,
                session.grouping.ordinal(), choice -> {
                    session.grouping = options[choice];
                    redraw();
                });
    }

    private void contactMenu(View anchor, String id) {
        ConceptPopup.choose(context, anchor, label("contact_actions"),
                new String[]{context.getString(R.string.identity_profile_message), label("open_profile")},
                new int[]{R.drawable.space_ui_chat, R.drawable.space_ui_user}, null, -1, choice -> {
                    if (choice == 0) {
                        openContactConversation(id);
                    } else {
                        host.openProfile(id);
                    }
                });
    }

    private MessagingData.Thread thread(String id) {
        MessagingData.Thread existing = data.thread(id);
        String role = session.newContacts().get(id);
        return existing != null ? existing : role == null ? null : new MessagingData.Thread(identities.profile(id), role);
    }

    private IdentityPresentation mark(MessagingData.Thread thread) {
        return thread.kind == MessagingData.Kind.DIRECT
                ? profiles.presentation(identities.profile(thread.id)) : thread.mark;
    }

    private void showConversationMenu(View anchor, MessagingData.Thread thread) {
        IdentityData.Profile peer = identities.profile(thread.id);
        List<ConceptPopup.Action> actions = new ArrayList<>();
        if (!peer.owned && !peer.savedContact && !session.addedContacts.containsKey(peer.id)) {
            actions.add(new ConceptPopup.Action(label("add_contact"), R.drawable.space_ui_users,
                    () -> chooseContactProfile(anchor, thread)));
        }
        actions.add(new ConceptPopup.Action(label("open_profile"), R.drawable.space_ui_user,
                () -> host.openProfile(thread.id)));
        ConceptPopup.actionMenu(context, anchor, label("conversation"), actions);
    }

    private void chooseContactProfile(View anchor, MessagingData.Thread thread) {
        List<IdentityData.Profile> people = profiles.ownedProfiles(identities);
        String[] names = new String[people.size()];
        String[] descriptions = new String[names.length];
        int selected = 0;
        for (int index = 0; index < people.size(); index++) {
            IdentityData.Profile profile = people.get(index);
            names[index] = profiles.presentation(profile).name;
            descriptions[index] = profiles.fields(profile).occupation;
            if (profile.id.equals(thread.contextId)) {
                selected = index;
            }
        }
        ConceptPopup.chooseWithArtwork(context, anchor, label("add_contact"), names, descriptions,
                index -> contextPortrait(people.get(index)), selected, people.size() > 1 ? 0 : -1,
                index -> session.addedContacts.put(thread.id, people.get(index).id));
    }

    private boolean roomPreferencesAvailable(MessagingData.Thread thread) {
        return thread.kind != MessagingData.Kind.DIRECT && !thread.spaceId.isEmpty()
                && host.canAccessRoom(thread.spaceId, thread.id, true);
    }

    private void showRoomPreferences(View anchor, MessagingData.Thread thread) {
        List<ConceptPopup.Action> commands = Arrays.asList(
                new ConceptPopup.Action(label("room_search_messages"), null, R.drawable.space_ui_search, true,
                        () -> views.searchRoomMessages(session.history(thread), context.getString(R.string.close),
                                message -> host.openMessage(thread.id, message.id))),
                new ConceptPopup.Action(label("room_boosts"), R.drawable.cocoon_bolt, null),
                new ConceptPopup.Action(label("room_report"), R.drawable.cocoon_shield, null));
        if (!roomPreferencesAvailable(thread)) {
            ConceptPopup.actionMenu(context, anchor, thread.mark.name, commands);
            return;
        }
        boolean followed = host.spaceConversationVisible(thread.spaceId, thread.id, thread.initiallyVisible);
        boolean muted = session.isMuted(thread);
        String notifications = context.getString(R.string.messaging_room_notifications);
        ConceptPopup.toggles(context, anchor, thread.mark.name,
                new String[] {context.getString(R.string.messaging_room_following), notifications},
                new String[] {context.getString(R.string.messaging_room_following_action), notifications},
                new int[] {R.drawable.space_ui_list, muted ? R.drawable.room_bell_off : R.drawable.room_bell},
                new boolean[] {followed, !muted}, commands, index -> {
                    if (!roomPreferencesAvailable(thread)) {
                        return;
                    }
                    if (index == 0) {
                        host.toggleSpaceConversationFollowing(thread.spaceId, thread.id);
                    } else {
                        session.toggleMuted(thread);
                    }
                });
    }

    private String preview(MessagingViews.Message message, String fallback) {
        if (message == null) {
            return fallback;
        }
        String body = message.text.isEmpty() ? message.title : message.text;
        return message.own ? format("own_preview", body) : body;
    }

    private void redraw() {
        host.redraw();
    }

    private String currentContext() {
        return profiles.effectiveContext(host.contextId());
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private String label(String key) {
        if ("room_menu".equals(key)) {
            return context.getString(R.string.messaging_room_menu);
        }
        return format(key);
    }

    private String format(String key, Object... arguments) {
        int identifier = DemoResources.string("messaging_" + key);
        if (identifier == 0) {
            throw new IllegalArgumentException("Missing messaging label " + key);
        }
        return arguments.length == 0 ? context.getString(identifier) : context.getString(identifier, arguments);
    }
}
