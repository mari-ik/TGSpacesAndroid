package dev.enodia.spaces.demo;

import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;

public class DemoNavigationTest {
    private final DemoState state = new DemoState();
    private final Host host = new Host();
    private final DemoNavigation navigation = new DemoNavigation(state, host);

    public DemoNavigationTest() {
        state.home = new HomeSession(Collections.emptySet(), Collections.emptySet(), 2);
    }

    @Test
    public void rejectedPublicationRoutesCannotChangeCurrentScreen() {
        state.home.open(HomeSession.Page.PROFILE, "self");
        for (String route : new String[] {"post:private", "article:private", "discussion:private",
                "compose-publication:private", "assistant:unavailable", "gift:missing-owner", "unknown"}) {
            navigation.open(route);
            assertEquals(HomeSession.Page.PROFILE, state.home.current().page);
            assertEquals("self", state.home.current().id);
        }
        assertEquals(0, host.renders);
        host.allowed = true;
        navigation.open("discussion:public");
        assertEquals(HomeSession.Page.DISCUSSION, state.home.current().page);
        assertEquals("public", state.home.current().id);
        assertEquals(1, host.renders);
    }

    @Test
    public void savedShortcutClearsStaleCollectionFilters() {
        state.saved.query = "old search";
        state.saved.type = SavedSession.MaterialType.FILES;
        navigation.open("collection:work");
        assertEquals(SavedSession.Mode.LISTS, state.saved.mode);
        assertEquals("work", state.saved.activeList);
        assertEquals("", state.saved.query);
        assertEquals(SavedSession.MaterialType.ALL, state.saved.type);

        navigation.open("saved");
        assertEquals(SavedSession.Mode.ALL, state.saved.mode);
        assertNull(state.saved.activeList);
        assertEquals(HomeSession.Page.SAVED, state.home.current().page);
    }

    @Test
    public void guestPreviewCannotEnterAccountAutoReplySetup() {
        state.profiles.preview("personal");
        navigation.open("reply-bots");
        assertEquals(HomeSession.Page.HOME, state.home.current().page);
        assertEquals(0, host.renders);

        state.profiles.closePreview();
        navigation.open("reply-bots");
        assertEquals(HomeSession.Page.REPLY_BOTS, state.home.current().page);
        assertEquals(1, host.renders);
    }

    @Test
    public void liveFocusCanOnlyStartFromFeedAndKeepsSelectedPost() {
        state.reading.livePost("selected");
        navigation.open("live-focus");
        assertEquals(HomeSession.Page.HOME, state.home.current().page);
        assertEquals("", state.reading.liveFocusPost());

        navigation.open("live");
        navigation.open("live-focus");
        assertEquals(HomeSession.Page.LIVE_FOCUS, state.home.current().page);
        assertEquals("selected", state.reading.liveFocusPost());
        assertTrue(state.home.back());
        assertEquals(HomeSession.Page.LIVE, state.home.current().page);
    }

    @Test
    public void giftRoutesPreserveOwnerAndGiftIdentifiers() {
        navigation.open("gift:personal:gift-id");
        assertEquals(HomeSession.Page.PROFILE_GIFT, state.home.current().page);
        assertEquals("personal:gift-id", state.home.current().id);
        navigation.open("space-gifts:brand:detail:gift-id");
        assertEquals(HomeSession.Page.SPACE_GIFTS, state.home.current().page);
        assertEquals("brand:detail:gift-id", state.home.current().id);
        navigation.open("space-gifts:brand");
        assertEquals("brand:owned", state.home.current().id);
        navigation.open("home");
        assertEquals(HomeSession.Page.HOME, state.home.current().page);
        assertFalse(state.home.back());
    }

    private static final class Host implements DemoNavigation.Host {
        int renders;
        boolean allowed;

        @Override public void render() { renders++; }
        @Override public void openContactConversation(String id) { }
        @Override public boolean openAssistant(String id) { return allowed; }
        @Override public boolean beginPublication(String id) { return allowed; }
        @Override public boolean canOpenPublication(String id) { return allowed; }
        @Override public void showRouteInformation(String route) { }
        @Override public void showRouteMenu(String id) { }
    }
}
