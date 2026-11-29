package dev.enodia.spaces.demo;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class HomeSessionTest {
    private static HomeSession session() {
        return new HomeSession(new HashSet<>(Arrays.asList("mira", "editor")),
                Collections.singleton("mira"), 2);
    }

    @Test
    public void returningHomeDiscardsNestedMarketHistory() {
        HomeSession session = session();
        session.open(HomeSession.Page.MARKET, "assistants");
        session.open(HomeSession.Page.LISTING, "editor");
        session.open(HomeSession.Page.ASSISTANT_CONNECTION, "editor");
        session.open(HomeSession.Page.HOME, "");

        assertEquals(HomeSession.Page.HOME, session.current().page);
        assertFalse(session.back());
        session.open(HomeSession.Page.PROFILE, "self");
        assertEquals(HomeSession.Page.HOME, session.previous().page);
    }

    @Test
    public void repeatedDestinationDoesNotAddExtraBackSteps() {
        HomeSession session = session();
        session.open(HomeSession.Page.MARKET, "assistants");
        session.open(HomeSession.Page.MARKET, "assistants");
        assertTrue(session.back());
        assertEquals(HomeSession.Page.HOME, session.current().page);
        assertFalse(session.back());
    }

    @Test
    public void installationAndModelConnectionAreSeparateSteps() {
        HomeSession session = session();
        assertTrue(session.isAssistantReady("mira"));
        assertTrue(session.isInstalled("editor"));
        assertFalse(session.isAssistantReady("editor"));
        assertFalse(session.reply("editor", "Question", "Answer", 1));

        session.connect("editor", HomeSession.Mode.TELEGRAM);
        assertTrue(session.isAssistantReady("editor"));
        session.disconnect("editor");
        assertTrue(session.isInstalled("editor"));
        assertFalse(session.isAssistantReady("editor"));
        assertTrue(session.conversation("editor").isEmpty());
    }

    @Test
    public void telegramAllowanceCannotProduceExtraReplies() {
        HomeSession session = session();
        session.connect("editor", HomeSession.Mode.TELEGRAM);
        assertEquals(2, session.requestsLeft("editor"));
        assertTrue(session.reply("editor", "First", "One", 10));
        assertTrue(session.reply("editor", "Second", "Two", 20));
        assertFalse(session.reply("editor", "Third", "Three", 30));
        assertEquals(0, session.requestsLeft("editor"));
        assertEquals(2, session.conversation("editor").size());
        assertEquals("Second", session.conversation("editor").get(1).question);
        assertEquals(20L, session.conversation("editor").get(1).timeMillis);
        assertTrue(session.reply("mira", "Independent", "Reply", 40));
    }

    @Test
    public void ownConnectionDoesNotConsumeTelegramAllowance() {
        HomeSession session = session();
        session.connect("editor", HomeSession.Mode.OWN);
        for (int index = 0; index < 4; index++) {
            assertTrue(session.reply("editor", "Question", "Answer", index));
        }
        assertEquals(-1, session.requestsLeft("editor"));
        session.connect("editor", HomeSession.Mode.TELEGRAM);
        assertEquals(2, session.requestsLeft("editor"));
        assertEquals(4, session.conversation("editor").size());
    }

    @Test
    public void assistantInitializationIsDefensive() {
        Set<String> installed = new HashSet<>(Collections.singleton("mira"));
        HomeSession session = new HomeSession(installed, Collections.singleton("mira"), 1);
        installed.clear();
        assertTrue(session.isAssistantReady("mira"));
        assertThrows(IllegalStateException.class, () -> session.connect("unknown", HomeSession.Mode.OWN));
        assertThrows(IllegalStateException.class, () -> session.connect("mira", HomeSession.Mode.OWN));
        assertThrows(IllegalArgumentException.class,
                () -> new HomeSession(Collections.emptySet(), Collections.singleton("mira"), 1));
    }
}
